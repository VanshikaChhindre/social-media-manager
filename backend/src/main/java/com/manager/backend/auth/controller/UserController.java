package com.manager.backend.auth.controller;

import com.manager.backend.auth.dto.MeResponseDto;
import com.manager.backend.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    @GetMapping("/me")
    public MeResponseDto getUserId(Long id) {
        return userService.getUserId(id);
    }
}
