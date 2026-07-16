package com.pfd.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "downloads")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Download {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 1000)
    private String fileUrl;

    private String fileName;

    private int threadCount;

    @Enumerated(EnumType.STRING)
    private DownloadStatus status;

    private long totalSize;

    private long downloadedSize;

    private int progress;

    @Builder.Default
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt;

    public enum DownloadStatus {
        PENDING, IN_PROGRESS, PAUSED, COMPLETED, CANCELLED, FAILED
    }
}
