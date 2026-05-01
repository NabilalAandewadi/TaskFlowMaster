package com.taskflow.service;

import com.taskflow.dto.request.RegisterRequest;
import com.taskflow.dto.response.AuthResponse;
import com.taskflow.exception.BadRequestException;
import com.taskflow.model.User;
import com.taskflow.repository.UserRepository;
import com.taskflow.security.JwtTokenProvider;
import com.taskflow.service.impl.AuthService;
import com.taskflow.util.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("AuthService Unit Tests")
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock PasswordEncoder passwordEncoder;
    @Mock AuthenticationManager authenticationManager;
    @Mock JwtTokenProvider jwtTokenProvider;
    @Mock UserMapper userMapper;

    @InjectMocks AuthService authService;

    private RegisterRequest validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new RegisterRequest();
        validRequest.setUsername("john_doe");
        validRequest.setEmail("john@example.com");
        validRequest.setPassword("Secure#123");
        validRequest.setFullName("John Doe");
    }

    @Test
    @DisplayName("register() succeeds with valid, unique credentials")
    void register_withValidRequest_returnsAuthResponse() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername(anyString())).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("$hashed");

        User savedUser = User.builder()
            .id(1L).username("john_doe").email("john@example.com")
            .password("$hashed").role(User.Role.USER).build();
        when(userRepository.save(any(User.class))).thenReturn(savedUser);

        Authentication mockAuth = mock(Authentication.class);
        when(authenticationManager.authenticate(any())).thenReturn(mockAuth);
        when(jwtTokenProvider.generateAccessToken(any(Authentication.class))).thenReturn("access-token");
        when(jwtTokenProvider.generateRefreshToken(anyString())).thenReturn("refresh-token");
        when(userMapper.toResponse(any())).thenReturn(null);
        when(userRepository.findById(any())).thenReturn(Optional.of(savedUser));

        AuthResponse response = authService.register(validRequest);

        assertThat(response.getAccessToken()).isEqualTo("access-token");
        assertThat(response.getRefreshToken()).isEqualTo("refresh-token");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("register() throws BadRequestException when email already exists")
    void register_withDuplicateEmail_throwsBadRequest() {
        when(userRepository.existsByEmail("john@example.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(validRequest))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("Email address is already registered");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("register() throws BadRequestException when username already taken")
    void register_withDuplicateUsername_throwsBadRequest() {
        when(userRepository.existsByEmail(anyString())).thenReturn(false);
        when(userRepository.existsByUsername("john_doe")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(validRequest))
            .isInstanceOf(BadRequestException.class)
            .hasMessageContaining("Username is already taken");
    }
}
