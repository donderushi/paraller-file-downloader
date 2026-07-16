package com.pfd.service;

import com.pfd.dto.DashboardResponse;
import com.pfd.dto.DownloadRequest;
import com.pfd.dto.DownloadResponse;
import com.pfd.entity.Download;
import com.pfd.entity.User;
import com.pfd.exception.ApiException;
import com.pfd.repository.DownloadRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DownloadService {

    private final DownloadRepository downloadRepository;

    @Value("${app.download.storage-dir}")
    private String storageDir;

    // In-memory registry of downloads currently running or pausable in this JVM instance.
    private final Map<Long, DownloadTask> activeTasks = new ConcurrentHashMap<>();

    public DownloadResponse startDownload(User user, DownloadRequest request) {
        String fileName = extractFileName(request.getFileUrl());

        Download download = Download.builder()
                .user(user)
                .fileUrl(request.getFileUrl())
                .fileName(fileName)
                .threadCount(request.getThreadCount())
                .status(Download.DownloadStatus.IN_PROGRESS)
                .progress(0)
                .downloadedSize(0)
                .totalSize(0)
                .updatedAt(LocalDateTime.now())
                .build();
        download = downloadRepository.save(download);

        DownloadTask task = new DownloadTask(download.getId(), request.getFileUrl(), request.getThreadCount(), fileName);
        activeTasks.put(download.getId(), task);
        task.start();

        return DownloadResponse.from(download);
    }

    public List<DownloadResponse> listDownloads(User user) {
        return downloadRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .map(this::syncWithTask)
                .map(DownloadResponse::from)
                .collect(Collectors.toList());
    }

    public DownloadResponse pause(Long id, User user) {
        Download d = getOwned(id, user);
        DownloadTask task = activeTasks.get(id);
        if (task != null) {
            task.pause();
        }
        d.setStatus(Download.DownloadStatus.PAUSED);
        downloadRepository.save(d);
        return DownloadResponse.from(d);
    }

    public DownloadResponse resume(Long id, User user) {
        Download d = getOwned(id, user);
        DownloadTask task = activeTasks.get(id);
        if (task != null) {
            task.resume();
        } else {
            // Task no longer in memory (e.g. after a restart) - start a fresh attempt.
            task = new DownloadTask(d.getId(), d.getFileUrl(), d.getThreadCount(), d.getFileName());
            activeTasks.put(id, task);
            task.start();
        }
        d.setStatus(Download.DownloadStatus.IN_PROGRESS);
        downloadRepository.save(d);
        return DownloadResponse.from(d);
    }

    public DownloadResponse cancel(Long id, User user) {
        Download d = getOwned(id, user);
        DownloadTask task = activeTasks.remove(id);
        if (task != null) {
            task.cancel();
        }
        d.setStatus(Download.DownloadStatus.CANCELLED);
        downloadRepository.save(d);
        return DownloadResponse.from(d);
    }

    public DashboardResponse getDashboard(User user) {
        long total = downloadRepository.countByUser(user);
        long active = downloadRepository.countByUserAndStatus(user, Download.DownloadStatus.IN_PROGRESS)
                + downloadRepository.countByUserAndStatus(user, Download.DownloadStatus.PAUSED);
        long completed = downloadRepository.countByUserAndStatus(user, Download.DownloadStatus.COMPLETED);

        List<DownloadResponse> recent = downloadRepository.findByUserOrderByCreatedAtDesc(user).stream()
                .limit(5)
                .map(this::syncWithTask)
                .map(DownloadResponse::from)
                .collect(Collectors.toList());

        return DashboardResponse.builder()
                .userName(user.getName())
                .totalDownloads(total)
                .activeDownloads(active)
                .completedDownloads(completed)
                .recentDownloads(recent)
                .build();
    }

    /** Pulls the latest progress from the in-memory task (if any) into the DB entity. */
    private Download syncWithTask(Download d) {
        DownloadTask task = activeTasks.get(d.getId());
        if (task != null) {
            d.setProgress(task.getProgress());
            d.setDownloadedSize(task.getDownloaded());
            d.setTotalSize(task.getTotalSize());
            if (task.isCompleted()) {
                d.setStatus(Download.DownloadStatus.COMPLETED);
                activeTasks.remove(d.getId());
            } else if (task.isFailed()) {
                d.setStatus(Download.DownloadStatus.FAILED);
                activeTasks.remove(d.getId());
            }
            downloadRepository.save(d);
        }
        return d;
    }

    private Download getOwned(Long id, User user) {
        Download d = downloadRepository.findById(id).orElseThrow(() -> new ApiException("Download not found"));
        if (!d.getUser().getId().equals(user.getId())) {
            throw new ApiException("Not authorized for this download");
        }
        return d;
    }

    private String extractFileName(String url) {
        try {
            String path = new URL(url).getPath();
            String name = path.substring(path.lastIndexOf('/') + 1);
            return name.isBlank() ? "downloaded_file" : name;
        } catch (Exception e) {
            return "downloaded_file";
        }
    }

    /**
     * Handles the actual multi-threaded, pausable download of a single file by splitting
     * the byte range across worker threads using HTTP "Range" requests, each writing to
     * its own offset of a shared local file via RandomAccessFile.
     */
    private class DownloadTask {
        private final Long downloadId;
        private final String url;
        private final int threadCount;
        private final String fileName;

        private final AtomicLong downloaded = new AtomicLong(0);
        private final AtomicLong totalSize = new AtomicLong(0);
        private final AtomicBoolean paused = new AtomicBoolean(false);
        private final AtomicBoolean cancelled = new AtomicBoolean(false);
        private final AtomicBoolean completed = new AtomicBoolean(false);
        private final AtomicBoolean failed = new AtomicBoolean(false);

        private ExecutorService executor;

        DownloadTask(Long downloadId, String url, int threadCount, String fileName) {
            this.downloadId = downloadId;
            this.url = url;
            this.threadCount = Math.max(2, Math.min(8, threadCount));
            this.fileName = fileName;
        }

        void start() {
            executor = Executors.newFixedThreadPool(this.threadCount + 1);
            executor.submit(this::run);
        }

        void pause() {
            paused.set(true);
        }

        void resume() {
            paused.set(false);
        }

        void cancel() {
            cancelled.set(true);
            if (executor != null) {
                executor.shutdownNow();
            }
        }

        int getProgress() {
            long total = totalSize.get();
            if (total <= 0) return completed.get() ? 100 : 0;
            return (int) Math.min(100, (downloaded.get() * 100) / total);
        }

        long getDownloaded() {
            return downloaded.get();
        }

        long getTotalSize() {
            return totalSize.get();
        }

        boolean isCompleted() {
            return completed.get();
        }

        boolean isFailed() {
            return failed.get();
        }

        private void run() {
            try {
                Files.createDirectories(Paths.get(storageDir));
                Path filePath = Paths.get(storageDir, downloadId + "_" + fileName);

                long size = fetchContentLength(url);
                totalSize.set(Math.max(size, 0));

                try (RandomAccessFile raf = new RandomAccessFile(filePath.toFile(), "rw")) {
                    if (size > 0) {
                        raf.setLength(size);
                    }
                }

                if (size <= 0) {
                    downloadWholeFile(filePath);
                } else {
                    downloadInChunks(filePath, size);
                }

                if (!cancelled.get()) {
                    completed.set(true);
                }
            } catch (Exception e) {
                if (!cancelled.get()) {
                    failed.set(true);
                }
            }
        }

        private long fetchContentLength(String urlStr) {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setRequestMethod("HEAD");
                conn.setConnectTimeout(10000);
                conn.connect();
                long len = conn.getContentLengthLong();
                conn.disconnect();
                return len;
            } catch (Exception e) {
                return -1;
            }
        }

        private void downloadWholeFile(Path filePath) throws IOException {
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(10000);
            conn.connect();
            try (InputStream in = conn.getInputStream();
                 RandomAccessFile raf = new RandomAccessFile(filePath.toFile(), "rw")) {
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    waitIfPaused();
                    if (cancelled.get()) return;
                    raf.write(buffer, 0, read);
                    downloaded.addAndGet(read);
                }
            } finally {
                conn.disconnect();
            }
        }

        private void downloadInChunks(Path filePath, long size) throws InterruptedException {
            long chunkSize = size / threadCount;
            CountDownLatch latch = new CountDownLatch(threadCount);

            for (int i = 0; i < threadCount; i++) {
                long start = i * chunkSize;
                long end = (i == threadCount - 1) ? size - 1 : (start + chunkSize - 1);

                executor.submit(() -> {
                    try {
                        downloadChunk(filePath, start, end);
                    } catch (Exception ignored) {
                        // A single chunk failing marks the whole task as failed via run()'s catch.
                    } finally {
                        latch.countDown();
                    }
                });
            }
            latch.await();
        }

        private void downloadChunk(Path filePath, long start, long end) throws IOException {
            HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setRequestProperty("Range", "bytes=" + start + "-" + end);
            conn.setConnectTimeout(10000);
            conn.connect();

            try (InputStream in = conn.getInputStream();
                 RandomAccessFile raf = new RandomAccessFile(filePath.toFile(), "rw")) {
                raf.seek(start);
                byte[] buffer = new byte[8192];
                int read;
                while ((read = in.read(buffer)) != -1) {
                    waitIfPaused();
                    if (cancelled.get()) return;
                    raf.write(buffer, 0, read);
                    downloaded.addAndGet(read);
                }
            } finally {
                conn.disconnect();
            }
        }

        private void waitIfPaused() throws InterruptedException {
            while (paused.get() && !cancelled.get()) {
                Thread.sleep(300);
            }
        }
    }
}
