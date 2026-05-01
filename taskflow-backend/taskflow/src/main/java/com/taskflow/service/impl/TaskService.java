package com.taskflow.service.impl;

import com.taskflow.dto.request.CreateTaskRequest;
import com.taskflow.dto.request.UpdateTaskRequest;
import com.taskflow.dto.response.TaskResponse;
import com.taskflow.dto.response.TeamSummaryResponse;
import com.taskflow.exception.AccessDeniedException;
import com.taskflow.exception.BadRequestException;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.model.Notification.NotificationType;
import com.taskflow.model.Task;
import com.taskflow.model.Task.TaskStatus;
import com.taskflow.model.Team;
import com.taskflow.model.User;
import com.taskflow.repository.AttachmentRepository;
import com.taskflow.repository.CommentRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.TeamRepository;
import com.taskflow.security.UserPrincipal;
import com.taskflow.util.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Core task management: create, read, update, delete, assign, complete, filter, search.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TaskService {

    private final TaskRepository taskRepository;
    private final CommentRepository commentRepository;
    private final AttachmentRepository attachmentRepository;
    private final TeamRepository teamRepository;
    private final UserService userService;
    private final TeamService teamService;
    private final NotificationService notificationService;
    private final UserMapper userMapper;

    // ------------------------------------------------------------------ CREATE
    @Transactional
    public TaskResponse createTask(UserPrincipal principal, CreateTaskRequest request) {
        User creator = userService.getUser(principal.getId());

        Team team = null;
        if (request.getTeamId() != null) {
            team = teamService.getTeamById(request.getTeamId());
            teamService.requireMember(team, principal.getId());
        }

        User assignee = null;
        if (request.getAssigneeId() != null) {
            assignee = userService.getUser(request.getAssigneeId());
            if (team != null) {
                final Team finalTeam = team;
                final User finalAssignee = assignee;
                boolean assigneeIsMember = finalTeam.getMembers().stream()
                    .anyMatch(m -> m.getId().equals(finalAssignee.getId()));
                if (!assigneeIsMember) {
                    throw new BadRequestException("Assignee must be a member of the team");
                }
            }
        }

        Task task = Task.builder()
            .title(request.getTitle())
            .description(request.getDescription())
            .dueDate(request.getDueDate())
            .priority(request.getPriority())
            .creator(creator)
            .assignee(assignee)
            .team(team)
            .build();

        taskRepository.save(task);

        // Notify assignee if different from creator
        if (assignee != null && !assignee.getId().equals(creator.getId())) {
            notificationService.sendNotification(
                assignee,
                "New task assigned",
                creator.getFullName() + " assigned you: "" + task.getTitle() + """,
                NotificationType.TASK_ASSIGNED,
                task.getId()
            );
        }

        return toResponse(task);
    }

    // ------------------------------------------------------------------ READ
    @Transactional(readOnly = true)
    public TaskResponse getTask(Long taskId, UserPrincipal principal) {
        Task task = getTaskById(taskId);
        checkReadAccess(task, principal.getId());
        return toResponse(task);
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> getMyTasks(UserPrincipal principal, TaskStatus status,
                                          Pageable pageable) {
        User user = userService.getUser(principal.getId());
        Page<Task> tasks = (status != null)
            ? taskRepository.findByAssigneeAndStatus(user, status, pageable)
            : taskRepository.findByAssignee(user, pageable);
        return tasks.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> getTeamTasks(Long teamId, UserPrincipal principal,
                                            TaskStatus status, Pageable pageable) {
        teamService.requireMember(teamService.getTeamById(teamId), principal.getId());
        Page<Task> tasks = (status != null)
            ? taskRepository.findByTeamIdAndStatus(teamId, status, pageable)
            : taskRepository.findByTeamId(teamId, pageable);
        return tasks.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<TaskResponse> searchTasks(String query, Long teamId, TaskStatus status,
                                           UserPrincipal principal, Pageable pageable) {
        if (teamId != null) {
            teamService.requireMember(teamService.getTeamById(teamId), principal.getId());
        }
        return taskRepository.search(query, teamId, status, pageable).map(this::toResponse);
    }

    // ------------------------------------------------------------------ UPDATE
    @Transactional
    public TaskResponse updateTask(Long taskId, UpdateTaskRequest request,
                                    UserPrincipal principal) {
        Task task = getTaskById(taskId);
        checkWriteAccess(task, principal.getId());
        User currentUser = userService.getUser(principal.getId());

        if (request.getTitle() != null)       task.setTitle(request.getTitle());
        if (request.getDescription() != null) task.setDescription(request.getDescription());
        if (request.getPriority() != null)    task.setPriority(request.getPriority());
        if (request.getDueDate() != null)     task.setDueDate(request.getDueDate());

        // Status transition
        if (request.getStatus() != null && !request.getStatus().equals(task.getStatus())) {
            task.setStatus(request.getStatus());
            if (request.getStatus() == TaskStatus.COMPLETED) {
                task.setCompletedAt(LocalDateTime.now());
            } else {
                task.setCompletedAt(null);
            }
            // Notify creator on completion (if different from updater)
            if (request.getStatus() == TaskStatus.COMPLETED
                    && !task.getCreator().getId().equals(principal.getId())) {
                notificationService.sendNotification(
                    task.getCreator(),
                    "Task completed",
                    currentUser.getFullName() + " completed: "" + task.getTitle() + """,
                    NotificationType.TASK_COMPLETED,
                    task.getId()
                );
            }
        }

        // Re-assignment
        if (request.getAssigneeId() != null) {
            User newAssignee = userService.getUser(request.getAssigneeId());
            boolean changed = task.getAssignee() == null
                || !task.getAssignee().getId().equals(request.getAssigneeId());

            task.setAssignee(newAssignee);

            if (changed && !newAssignee.getId().equals(principal.getId())) {
                notificationService.sendNotification(
                    newAssignee,
                    "Task assigned to you",
                    currentUser.getFullName() + " assigned you: "" + task.getTitle() + """,
                    NotificationType.TASK_ASSIGNED,
                    task.getId()
                );
            }
        }

        // Notify assignee of general update
        if (task.getAssignee() != null
                && !task.getAssignee().getId().equals(principal.getId())
                && request.getStatus() == null) {
            notificationService.sendNotification(
                task.getAssignee(),
                "Task updated",
                currentUser.getFullName() + " updated: "" + task.getTitle() + """,
                NotificationType.TASK_UPDATED,
                task.getId()
            );
        }

        return toResponse(taskRepository.save(task));
    }

    // ------------------------------------------------------------------ DELETE
    @Transactional
    public void deleteTask(Long taskId, UserPrincipal principal) {
        Task task = getTaskById(taskId);
        // Only creator or team owner can delete
        boolean isCreator = task.getCreator().getId().equals(principal.getId());
        boolean isTeamOwner = task.getTeam() != null
            && task.getTeam().getOwner().getId().equals(principal.getId());
        if (!isCreator && !isTeamOwner) {
            throw new AccessDeniedException("You do not have permission to delete this task");
        }
        taskRepository.delete(task);
    }

    // ------------------------------------------------------------------ HELPERS
    public Task getTaskById(Long id) {
        return taskRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Task", id));
    }

    private void checkReadAccess(Task task, Long userId) {
        boolean isCreator  = task.getCreator().getId().equals(userId);
        boolean isAssignee = task.getAssignee() != null && task.getAssignee().getId().equals(userId);
        boolean isMember   = task.getTeam() != null && teamRepository.isMember(task.getTeam().getId(), userId);
        if (!isCreator && !isAssignee && !isMember) {
            throw new AccessDeniedException("You do not have access to this task");
        }
    }

    private void checkWriteAccess(Task task, Long userId) {
        checkReadAccess(task, userId);
    }

    private TaskResponse toResponse(Task task) {
        long comments    = commentRepository.countByTaskId(task.getId());
        long attachments = attachmentRepository.countByTaskId(task.getId());
        boolean overdue  = task.getDueDate() != null
            && task.getDueDate().isBefore(LocalDate.now())
            && task.getStatus() != TaskStatus.COMPLETED
            && task.getStatus() != TaskStatus.CANCELLED;

        TeamSummaryResponse teamSummary = null;
        if (task.getTeam() != null) {
            teamSummary = TeamSummaryResponse.builder()
                .id(task.getTeam().getId())
                .name(task.getTeam().getName())
                .slug(task.getTeam().getSlug())
                .build();
        }

        return TaskResponse.builder()
            .id(task.getId())
            .title(task.getTitle())
            .description(task.getDescription())
            .status(task.getStatus())
            .priority(task.getPriority())
            .dueDate(task.getDueDate())
            .overdue(overdue)
            .creator(userMapper.toResponse(task.getCreator()))
            .assignee(task.getAssignee() != null ? userMapper.toResponse(task.getAssignee()) : null)
            .team(teamSummary)
            .commentCount(comments)
            .attachmentCount(attachments)
            .completedAt(task.getCompletedAt())
            .createdAt(task.getCreatedAt())
            .updatedAt(task.getUpdatedAt())
            .build();
    }
}
