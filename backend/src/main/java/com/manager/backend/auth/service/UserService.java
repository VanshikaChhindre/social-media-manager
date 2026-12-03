package com.manager.backend.auth.service;

import com.manager.backend.auth.dto.MeResponseDto;
import com.manager.backend.auth.entity.User;
import com.manager.backend.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    public MeResponseDto getUserId(Long userId) {
        User user = userRepository.findById(userId).orElseThrow();
        return new MeResponseDto(
                user.getId(), user.getName(),  user.getEmail()
        );
    }

}
