package com.pfd.repository;

import com.pfd.entity.Download;
import com.pfd.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DownloadRepository extends JpaRepository<Download, Long> {
    List<Download> findByUserOrderByCreatedAtDesc(User user);
    long countByUserAndStatus(User user, Download.DownloadStatus status);
    long countByUser(User user);
}
