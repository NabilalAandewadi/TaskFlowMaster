package com.taskflow.util;

import com.taskflow.dto.response.UserResponse;
import com.taskflow.model.User;
import org.springframework.stereotype.Component;

/**
 * Simple mapper from User entity to UserResponse DTO.
 * Keeps mapping logic in one place, avoiding duplication across services.
 */
@Component
public class UserMapper {

    public UserResponse toResponse(User user) {
        if (user == null) return null;
        return UserResponse.builder()
            .id(user.getId())
            .username(user.getUsername())
            .email(user.getEmail())
            .fullName(user.getFullName())
            .avatarUrl(user.getAvatarUrl())
            .bio(user.getBio())
            .role(user.getRole().name())
            .createdAt(user.getCreatedAt())
            .build();
    }
}
