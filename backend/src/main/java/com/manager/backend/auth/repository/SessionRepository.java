package com.manager.backend.auth.repository;

import com.manager.backend.auth.entity.SessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SessionRepository extends JpaRepository<SessionEntity, Long> {
    Optional<SessionEntity> findByRefreshTokenHash(String refreshTokenHash);
}