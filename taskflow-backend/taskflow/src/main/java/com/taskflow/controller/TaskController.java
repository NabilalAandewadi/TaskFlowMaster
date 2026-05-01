package com.taskflow.controller;

import com.taskflow.dto.request.CreateTaskRequest;
import com.taskflow.dto.request.UpdateTaskRequest;
import com.taskflow.dto.response.ApiResponse;
import com.taskflow.dto.response.TaskResponse;
import com.taskflow.model.Task.TaskStatus;
import com.taskflow.security.UserPrincipal;
import com.taskflow.service.impl.TaskService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tasks")
@RequiredArgsConstructor
@Tag(name = "Tasks", description = "Task CRUD, filtering, search, and assignment")
@SecurityRequirement(name = "bearerAuth")
public class TaskController {

    private final TaskService taskService;

    // ------------------------------------------------------------------ CREATE
    @PostMapping
    @Operation(summary = "Create a new task")
    public ResponseEntity<ApiResponse<TaskResponse>> createTask(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateTaskRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("Task created", taskService.createTask(principal, request)));
    }

    // ------------------------------------------------------------------ READ
    @GetMapping("/{id}")
    @Operation(summary = "Get a task by ID")
    public ResponseEntity<ApiResponse<TaskResponse>> getTask(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(ApiResponse.success(taskService.getTask(id, principal)));
    }

    @GetMapping("/my")
    @Operation(summary = "List tasks assigned to the current user")
    public ResponseEntity<ApiResponse<Page<TaskResponse>>> getMyTasks(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) TaskStatus status,
            @PageableDefault(size = 20, sort = "dueDate") Pageable pageable) {
        return ResponseEntity.ok(
            ApiResponse.success(taskService.getMyTasks(principal, status, pageable)));
    }

    @GetMapping("/teams/{teamId}")
    @Operation(summary = "List tasks for a specific team")
    public ResponseEntity<ApiResponse<Page<TaskResponse>>> getTeamTasks(
            @PathVariable Long teamId,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) TaskStatus status,
            @PageableDefault(size = 20, sort = "dueDate") Pageable pageable) {
        return ResponseEntity.ok(
            ApiResponse.success(taskService.getTeamTasks(teamId, principal, status, pageable)));
    }

    @GetMapping("/search")
    @Operation(summary = "Full-text search tasks by title or description")
    public ResponseEntity<ApiResponse<Page<TaskResponse>>> searchTasks(
            @RequestParam String q,
            @RequestParam(required = false) Long teamId,
            @RequestParam(required = false) TaskStatus status,
            @AuthenticationPrincipal UserPrincipal principal,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(
            ApiResponse.success(taskService.searchTasks(q, teamId, status, principal, pageable)));
    }

    // ------------------------------------------------------------------ UPDATE
    @PatchMapping("/{id}")
    @Operation(summary = "Update a task (partial update)")
    public ResponseEntity<ApiResponse<TaskResponse>> updateTask(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody UpdateTaskRequest request) {
        return ResponseEntity.ok(
            ApiResponse.success("Task updated", taskService.updateTask(id, request, principal)));
    }

    @PatchMapping("/{id}/complete")
    @Operation(summary = "Mark a task as completed")
    public ResponseEntity<ApiResponse<TaskResponse>> completeTask(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        UpdateTaskRequest req = new UpdateTaskRequest();
        req.setStatus(TaskStatus.COMPLETED);
        return ResponseEntity.ok(
            ApiResponse.success("Task completed", taskService.updateTask(id, req, principal)));
    }

    @PatchMapping("/{id}/assign/{userId}")
    @Operation(summary = "Assign a task to a user")
    public ResponseEntity<ApiResponse<TaskResponse>> assignTask(
            @PathVariable Long id,
            @PathVariable Long userId,
            @AuthenticationPrincipal UserPrincipal principal) {
        UpdateTaskRequest req = new UpdateTaskRequest();
        req.setAssigneeId(userId);
        return ResponseEntity.ok(
            ApiResponse.success("Task assigned", taskService.updateTask(id, req, principal)));
    }

    // ------------------------------------------------------------------ DELETE
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a task")
    public ResponseEntity<ApiResponse<Void>> deleteTask(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        taskService.deleteTask(id, principal);
        return ResponseEntity.ok(ApiResponse.success("Task deleted", null));
    }
}
