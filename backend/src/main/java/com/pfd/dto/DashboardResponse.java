package com.pfd.dto;

import lombok.*;

import java.util.List;

@Data @Builder
public class DashboardResponse {
    private String userName;
    private long totalDownloads;
    private long activeDownloads;
    private long completedDownloads;
    private List<DownloadResponse> recentDownloads;
}
