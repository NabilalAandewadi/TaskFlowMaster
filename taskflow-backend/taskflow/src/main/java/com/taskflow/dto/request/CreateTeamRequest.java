package com.taskflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/** Payload for creating a team */
@Data
public class CreateTeamRequest {
    @NotBlank @Size(max = 100)
    private String name;

    @Size(max = 500)
    private String description;
}
