package com.taskflow.controller;

import com.taskflow.dto.request.AiGenerateRequest;
import com.taskflow.dto.response.ApiResponse;
import com.taskflow.service.impl.AiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
@Tag(name = "AI Assistant", description = "Generative AI helpers for task creation")
@SecurityRequirement(name = "bearerAuth")
public class AiController {

    private final AiService aiService;

    @PostMapping("/generate-description")
    @Operation(
        summary = "Generate a task title + description from a brief prompt",
        description = "Uses the Anthropic Claude API to produce a polished task description. "
            + "Requires ANTHROPIC_API_KEY to be set in the environment."
    )
    public ResponseEntity<ApiResponse<Map<String, String>>> generateDescription(
            @Valid @RequestBody AiGenerateRequest request) {
        Map<String, String> result =
            aiService.generateDescription(request.getPrompt(), request.getContext());
        return ResponseEntity.ok(ApiResponse.success("Description generated", result));
    }
}
