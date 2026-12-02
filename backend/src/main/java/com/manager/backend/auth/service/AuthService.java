package com.manager.backend.auth.service;

import com.manager.backend.auth.dto.SignUpResponseDto;
import com.manager.backend.auth.dto.SignupRequestDto;
import com.manager.backend.auth.entity.User;
import com.manager.backend.auth.handler.DuplicateEmailException;
import com.manager.backend.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public SignUpResponseDto signup(SignupRequestDto signupRequestDto) {
        User user = userRepository.findByUsername(signupRequestDto.getUsername()).orElse(null);
        if(user != null) throw new IllegalArgumentException(("User already exists"));
        if (userRepository.existsByEmail(signupRequestDto.getEmail())) {
            throw new DuplicateEmailException("An account with this email already exists.");
        }

        user = userRepository.save(User.builder()
                .username(signupRequestDto.getUsername())
                .email(signupRequestDto.getEmail())
                .password(passwordEncoder.encode(signupRequestDto.getPassword()))
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build());
        return new SignUpResponseDto(user.getId(), user.getUsername());
    }
}
