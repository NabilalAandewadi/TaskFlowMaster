package com.taskflow.dto.response;

import lombok.*;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class CommentResponse {
    private Long id;
    private String content;
    private boolean edited;
    private UserResponse author;
    private Long taskId;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
