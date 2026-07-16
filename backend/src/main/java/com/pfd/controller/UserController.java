package com.pfd.controller;

import com.pfd.dto.ProfileUpdateRequest;
import com.pfd.entity.User;
import com.pfd.exception.ApiException;
import com.pfd.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/profile")
    public Map<String, String> profile(Authentication auth) {
        User user = userRepository.findByEmail(auth.getName()).orElseThrow();
        return Map.of("name", user.getName(), "email", user.getEmail());
    }

    @PutMapping("/profile")
    public Map<String, String> updateProfile(@RequestBody ProfileUpdateRequest request, Authentication auth) {
        User user = userRepository.findByEmail(auth.getName()).orElseThrow();

        if (request.getName() != null && !request.getName().isBlank()) {
            user.setName(request.getName());
        }

        if (request.getNewPassword() != null && !request.getNewPassword().isBlank()) {
            if (request.getCurrentPassword() == null ||
                    !passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
                throw new ApiException("Current password is incorrect");
            }
            user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        }

        userRepository.save(user);
        return Map.of("name", user.getName(), "email", user.getEmail());
    }
}
