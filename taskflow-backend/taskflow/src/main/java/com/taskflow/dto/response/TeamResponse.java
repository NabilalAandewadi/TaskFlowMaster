package com.taskflow.dto.response;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TeamResponse {
    private Long id;
    private String name;
    private String slug;
    private String description;
    private UserResponse owner;
    private List<UserResponse> members;
    private long taskCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
