package com.taskflow.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskflow.exception.BadRequestException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

/**
 * Integrates with Anthropic's Claude API to auto-generate rich task descriptions
 * or summaries from a brief user-supplied prompt — reducing manual writing effort.
 *
 * POST /api/ai/generate-description
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AiService {

    @Value("${app.ai.anthropic.api-key:}")
    private String apiKey;

    @Value("${app.ai.anthropic.model:claude-opus-4-5}")
    private String model;

    @Value("${app.ai.anthropic.base-url:https://api.anthropic.com/v1}")
    private String baseUrl;

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    private static final String SYSTEM_PROMPT = """
        You are a professional project management assistant specialising in writing clear,
        concise, and actionable task descriptions for software engineering teams.
        
        When given a brief task idea, respond with:
        1. A polished task DESCRIPTION (2-4 sentences) explaining what needs to be done and why.
        2. A SUMMARY (one sentence, ≤ 15 words) suitable for use as a task title.
        
        Return ONLY valid JSON in this exact shape:
        {
          "title": "...",
          "description": "..."
        }
        No markdown, no code blocks, no extra keys.
        """;

    /**
     * Calls the Anthropic Messages API and returns a generated title + description.
     *
     * @param prompt  brief task idea from the user
     * @param context optional extra context (e.g. team name, project goal)
     * @return map with keys "title" and "description"
     */
    public Map<String, String> generateDescription(String prompt, String context) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new BadRequestException(
                "AI integration is not configured. Set ANTHROPIC_API_KEY in environment variables.");
        }

        String userMessage = context != null && !context.isBlank()
            ? "Context: " + context + "\n\nTask idea: " + prompt
            : "Task idea: " + prompt;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("max_tokens", 512);
        body.put("system", SYSTEM_PROMPT);
        body.put("messages", List.of(
            Map.of("role", "user", "content", userMessage)
        ));

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-api-key", apiKey);
        headers.set("anthropic-version", "2023-06-01");

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response =
                restTemplate.postForEntity(baseUrl + "/messages", entity, String.class);

            JsonNode root = objectMapper.readTree(response.getBody());
            String text = root.path("content").get(0).path("text").asText();

            // Strip potential markdown code fences just in case
            text = text.replaceAll("```json|```", "").trim();

            JsonNode result = objectMapper.readTree(text);
            Map<String, String> out = new LinkedHashMap<>();
            out.put("title",       result.path("title").asText());
            out.put("description", result.path("description").asText());
            return out;

        } catch (Exception e) {
            log.error("AI generation failed: {}", e.getMessage(), e);
            throw new BadRequestException("AI description generation failed. Please try again.");
        }
    }
}
