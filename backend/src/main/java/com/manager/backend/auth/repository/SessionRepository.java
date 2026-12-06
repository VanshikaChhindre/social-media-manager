package com.manager.backend.auth.repository;

import com.manager.backend.auth.entity.Session;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SessionRepository extends JpaRepository<Session, Long> {
    Optional<Session> findByRefreshTokenHash(String refreshTokenHash);
    Optional<Session> findByRefreshTokenHashAndRevokedAtIsNull(String refreshTokenHash);
}