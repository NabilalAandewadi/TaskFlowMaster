package com.taskflow.service.impl;

import com.taskflow.dto.response.UserResponse;
import com.taskflow.exception.BadRequestException;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.model.User;
import com.taskflow.repository.UserRepository;
import com.taskflow.security.UserPrincipal;
import com.taskflow.util.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * User profile retrieval and update operations.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;

    @Transactional(readOnly = true)
    public UserResponse getProfile(UserPrincipal principal) {
        return userMapper.toResponse(getUser(principal.getId()));
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        return userMapper.toResponse(getUser(id));
    }

    /**
     * Partial profile update — only non-null fields in {@code updates} are applied.
     * Supported keys: fullName, bio, avatarUrl, password (requires currentPassword).
     */
    @Transactional
    public UserResponse updateProfile(UserPrincipal principal, Map<String, String> updates) {
        User user = getUser(principal.getId());

        if (updates.containsKey("fullName")) {
            user.setFullName(updates.get("fullName"));
        }
        if (updates.containsKey("bio")) {
            user.setBio(updates.get("bio"));
        }
        if (updates.containsKey("avatarUrl")) {
            user.setAvatarUrl(updates.get("avatarUrl"));
        }
        if (updates.containsKey("password")) {
            String current = updates.get("currentPassword");
            if (current == null || !passwordEncoder.matches(current, user.getPassword())) {
                throw new BadRequestException("Current password is incorrect");
            }
            user.setPassword(passwordEncoder.encode(updates.get("password")));
        }

        return userMapper.toResponse(userRepository.save(user));
    }

    // ------------------------------------------------------------------ helpers
    public User getUser(Long id) {
        return userRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
