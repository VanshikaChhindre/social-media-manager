package com.manager.backend.auth.dto;

public record LoginResponseDto(
        String jwt,
        Long id
) {
}
