package com.pfd.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class DownloadRequest {
    @NotBlank
    private String fileUrl;

    @Min(2) @Max(8)
    private int threadCount;
}
