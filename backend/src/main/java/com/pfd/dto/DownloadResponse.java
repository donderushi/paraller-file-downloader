package com.pfd.dto;

import com.pfd.entity.Download;
import lombok.*;

import java.time.LocalDateTime;

@Data @Builder
public class DownloadResponse {
    private Long id;
    private String fileUrl;
    private String fileName;
    private int threadCount;
    private String status;
    private long totalSize;
    private long downloadedSize;
    private int progress;
    private LocalDateTime createdAt;

    public static DownloadResponse from(Download d) {
        return DownloadResponse.builder()
                .id(d.getId())
                .fileUrl(d.getFileUrl())
                .fileName(d.getFileName())
                .threadCount(d.getThreadCount())
                .status(d.getStatus().name())
                .totalSize(d.getTotalSize())
                .downloadedSize(d.getDownloadedSize())
                .progress(d.getProgress())
                .createdAt(d.getCreatedAt())
                .build();
    }
}
