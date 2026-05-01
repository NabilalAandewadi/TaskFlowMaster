package com.taskflow.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Payload for POST /api/auth/register */
@Data
public class RegisterRequest {
    @NotBlank @Size(min = 3, max = 50)
    private String username;

    @Email @NotBlank
    private String email;

    @NotBlank @Size(min = 8, max = 100)
    private String password;

    @Size(max = 100)
    private String fullName;
}
