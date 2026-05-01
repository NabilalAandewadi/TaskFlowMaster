package com.taskflow.dto.response;

import lombok.*;

/** Lightweight team info embedded inside TaskResponse */
@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TeamSummaryResponse {
    private Long id;
    private String name;
    private String slug;
}
