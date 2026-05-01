package com.taskflow.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/** Payload for POST /api/ai/generate-description */
@Data
public class AiGenerateRequest {
    @NotBlank
    private String prompt; // user's brief task idea

    private String context; // optional extra context (team name, project goal, etc.)
}
