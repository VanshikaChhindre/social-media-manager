package com.manager.backend.auth.dto;

public record LoginResponseDto(
        String accessToken,
        String refreshToken,
        Long id
) {
}