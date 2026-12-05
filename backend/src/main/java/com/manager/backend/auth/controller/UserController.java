package com.manager.backend.auth.controller;

import com.manager.backend.auth.dto.MeResponseDto;
import com.manager.backend.auth.entity.User;
import com.manager.backend.auth.repository.UserRepository;
import com.manager.backend.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserRepository userRepository;

    @GetMapping("/me")
    public MeResponseDto getMe(Authentication authentication) {
//        User user = (User) authentication.getPrincipal();
//
//        return new MeResponseDto(
//                user.getId(),
//                user.getName(),
//                user.getEmail()
//        );

        //now security context consists of jwt instead of user details which is nimbus default
        Jwt jwt = (Jwt) authentication.getPrincipal();

        String email = jwt.getSubject();

        User user = userRepository.findByEmail(email)
                .orElseThrow();

        return new MeResponseDto(
                user.getId(),
                user.getName(),
                user.getEmail()
        );
    }
}
