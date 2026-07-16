package com.pfd.controller;

import com.pfd.dto.DownloadRequest;
import com.pfd.dto.DownloadResponse;
import com.pfd.entity.User;
import com.pfd.repository.UserRepository;
import com.pfd.service.DownloadService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/downloads")
@RequiredArgsConstructor
public class DownloadController {

    private final DownloadService downloadService;
    private final UserRepository userRepository;

    @PostMapping
    public DownloadResponse start(@Valid @RequestBody DownloadRequest request, Authentication auth) {
        return downloadService.startDownload(currentUser(auth), request);
    }

    @GetMapping
    public List<DownloadResponse> list(Authentication auth) {
        return downloadService.listDownloads(currentUser(auth));
    }

    @PutMapping("/{id}/pause")
    public DownloadResponse pause(@PathVariable Long id, Authentication auth) {
        return downloadService.pause(id, currentUser(auth));
    }

    @PutMapping("/{id}/resume")
    public DownloadResponse resume(@PathVariable Long id, Authentication auth) {
        return downloadService.resume(id, currentUser(auth));
    }

    @PutMapping("/{id}/cancel")
    public DownloadResponse cancel(@PathVariable Long id, Authentication auth) {
        return downloadService.cancel(id, currentUser(auth));
    }

    private User currentUser(Authentication auth) {
        String email = auth.getName();
        return userRepository.findByEmail(email).orElseThrow();
    }
}
