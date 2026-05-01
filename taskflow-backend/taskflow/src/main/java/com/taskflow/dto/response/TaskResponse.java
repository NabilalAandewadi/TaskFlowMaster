package com.taskflow.dto.response;

import com.taskflow.model.Task.Priority;
import com.taskflow.model.Task.TaskStatus;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data @Builder @NoArgsConstructor @AllArgsConstructor
public class TaskResponse {
    private Long id;
    private String title;
    private String description;
    private TaskStatus status;
    private Priority priority;
    private LocalDate dueDate;
    private boolean overdue;
    private UserResponse creator;
    private UserResponse assignee;
    private TeamSummaryResponse team;
    private long commentCount;
    private long attachmentCount;
    private LocalDateTime completedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
