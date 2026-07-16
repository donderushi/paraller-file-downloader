package com.pfd.controller;

import com.pfd.dto.DashboardResponse;
import com.pfd.entity.User;
import com.pfd.repository.UserRepository;
import com.pfd.service.DownloadService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DownloadService downloadService;
    private final UserRepository userRepository;

    @GetMapping
    public DashboardResponse dashboard(Authentication auth) {
        User user = userRepository.findByEmail(auth.getName()).orElseThrow();
        return downloadService.getDashboard(user);
    }
}
