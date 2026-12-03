package com.manager.backend.auth.service;

import com.manager.backend.auth.dto.SignUpResponseDto;
import com.manager.backend.auth.dto.SignupRequestDto;
import com.manager.backend.auth.entity.User;
import com.manager.backend.auth.handler.DuplicateEmailException;
import com.manager.backend.auth.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public SignUpResponseDto signup(SignupRequestDto dto) {

        String email = dto.email().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException("An account with this email already exists.");
        }

        try{
            User user = userRepository.saveAndFlush(User.builder() // flush so the constraint error happens here
                    .name(dto.name())
                    .email(dto.email())
                    .password(passwordEncoder.encode(dto.password()))
                    .build());
            return new SignUpResponseDto(user.getId(), user.getName());
        } catch (DataIntegrityViolationException e){
            throw new DuplicateEmailException(e.getMessage());
        }
    }
}
