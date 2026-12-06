package com.manager.backend.auth.controller;

import com.manager.backend.auth.dto.*;
import com.manager.backend.auth.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;
    @PostMapping("/signup")
    public ResponseEntity<SignUpResponseDto> signup(@Valid @RequestBody SignupRequestDto dto) {
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(authService.signup(dto));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDto> login(@Valid @RequestBody LoginRequestDto dto){
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(authService.login(dto));
    }

    @PostMapping("/refresh")
    public  ResponseEntity<LoginResponseDto> refresh(@Valid @RequestBody RefreshRequestDto dto) {
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(authService.refresh(dto.refreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody RefreshRequestDto dto) {

        authService.logout(dto.refreshToken());

        return ResponseEntity.noContent().build();
    }
}
