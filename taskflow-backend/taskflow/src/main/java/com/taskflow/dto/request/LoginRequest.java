package com.taskflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Payload for POST /api/auth/login — accepts username OR email */
@Data
public class LoginRequest {
    @NotBlank
    private String identifier; // username or email

    @NotBlank
    private String password;
}
