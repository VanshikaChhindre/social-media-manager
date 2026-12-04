package com.manager.backend.auth.service;

import com.manager.backend.auth.dto.LoginRequestDto;
import com.manager.backend.auth.dto.LoginResponseDto;
import com.manager.backend.auth.dto.SignUpResponseDto;
import com.manager.backend.auth.dto.SignupRequestDto;
import com.manager.backend.auth.entity.User;
import com.manager.backend.auth.util.DuplicateEmailException;
import com.manager.backend.auth.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Transactional
    public SignUpResponseDto signup(SignupRequestDto dto) {
        String email = dto.email().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new DuplicateEmailException("An account with this email already exists.");
        }

        try {
            User user = userRepository.saveAndFlush(User.builder()
                    .name(dto.name().trim())
                    .email(email)
                    .password(passwordEncoder.encode(dto.password()))
                            .emailVerified(false)
                            .status("active")
                    .build());
            return new SignUpResponseDto(user.getId(), user.getName());
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateEmailException("An account with this email already exists.");
        }
    }

    public LoginResponseDto login(LoginRequestDto dto) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.email(), dto.password())
        );
        User user = (User) authentication.getPrincipal();
        String token = jwtService.generateAccessToken(user);

        return new LoginResponseDto(token, user.getId());
    }
}
