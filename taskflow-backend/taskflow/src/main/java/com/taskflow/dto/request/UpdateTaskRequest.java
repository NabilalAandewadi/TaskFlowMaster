package com.taskflow.dto.request;

import com.taskflow.model.Task.Priority;
import com.taskflow.model.Task.TaskStatus;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/** Payload for PATCH /api/tasks/{id} — all fields optional */
@Data
public class UpdateTaskRequest {
    @Size(max = 255)
    private String title;

    private String description;

    private TaskStatus status;

    private Priority priority;

    private LocalDate dueDate;

    private Long assigneeId;
}
