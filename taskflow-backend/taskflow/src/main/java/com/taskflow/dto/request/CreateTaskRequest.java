package com.taskflow.dto.request;

import com.taskflow.model.Task.Priority;
import com.taskflow.model.Task.TaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/** Payload for creating a new task */
@Data
public class CreateTaskRequest {
    @NotBlank @Size(max = 255)
    private String title;

    private String description;

    private LocalDate dueDate;

    private Priority priority = Priority.MEDIUM;

    private Long assigneeId;

    private Long teamId;
}
