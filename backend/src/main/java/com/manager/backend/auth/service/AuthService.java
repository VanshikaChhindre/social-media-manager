package com.manager.backend.auth.service;

import com.manager.backend.auth.dto.LoginRequestDto;
import com.manager.backend.auth.dto.LoginResponseDto;
import com.manager.backend.auth.dto.SignUpResponseDto;
import com.manager.backend.auth.dto.SignupRequestDto;
import com.manager.backend.auth.entity.Session;
import com.manager.backend.auth.entity.User;
import com.manager.backend.auth.repository.SessionRepository;
import com.manager.backend.auth.util.DuplicateEmailException;
import com.manager.backend.auth.repository.UserRepository;
import com.manager.backend.auth.util.UnauthorizedException;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final SessionRepository sessionRepository;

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

    @Transactional
    public LoginResponseDto login(LoginRequestDto dto) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.email(), dto.password())
        );
        User user = (User) authentication.getPrincipal();
        String accessToken = jwtService.generateAccessToken(user);

        String refreshToken = refreshTokenService.generateRefreshToken();
        String refreshTokenHash = refreshTokenService.hashRefreshToken(refreshToken);

        Session session = new Session();
        session.setUser(user);
        session.setRefreshTokenHash(refreshTokenHash);
        session.setExpiresAt(Instant.now().plus(30, ChronoUnit.DAYS));

        sessionRepository.save(session);

        return new LoginResponseDto(accessToken, refreshToken, user.getId());
    }

    @Transactional
    public LoginResponseDto refresh(String rawRefreshToken) {
        String refreshTokenHash = refreshTokenService.hashRefreshToken(rawRefreshToken);
        Session oldSession = sessionRepository
                .findByRefreshTokenHashAndRevokedAtIsNull(refreshTokenHash)
                .orElseThrow(() -> new UnauthorizedException("Invalid refresh token"));

        if(oldSession.getExpiresAt().isBefore(Instant.now())){
            throw new UnauthorizedException("Refresh token expired");
        }

        User user = oldSession.getUser();

        oldSession.setRevokedAt(Instant.now());

        String accessToken = jwtService.generateAccessToken(user);

        String newRefreshToken =
                refreshTokenService.generateRefreshToken();

        String newRefreshTokenHash =
                refreshTokenService.hashRefreshToken(newRefreshToken);

        // Create new session
        Session newSession = new Session();
        newSession.setUser(user);
        newSession.setRefreshTokenHash(newRefreshTokenHash);
        newSession.setExpiresAt(
                Instant.now().plus(30, ChronoUnit.DAYS)
        );

        sessionRepository.save(oldSession);
        sessionRepository.save(newSession);

        return new LoginResponseDto(
                accessToken,
                newRefreshToken,
                user.getId()
        );

    }

    @Transactional
    public void logout(String rawRefreshToken) {

        String refreshTokenHash =
                refreshTokenService.hashRefreshToken(rawRefreshToken);

        Session session = sessionRepository
                .findByRefreshTokenHashAndRevokedAtIsNull(refreshTokenHash)
                .orElseThrow(() ->
                        new UnauthorizedException("Invalid refresh token"));

        session.setRevokedAt(Instant.now());

        sessionRepository.save(session);
    }
}
