package com.taskflow.service;

import com.taskflow.dto.request.CreateTaskRequest;
import com.taskflow.dto.request.UpdateTaskRequest;
import com.taskflow.dto.response.TaskResponse;
import com.taskflow.exception.AccessDeniedException;
import com.taskflow.model.Task;
import com.taskflow.model.Task.TaskStatus;
import com.taskflow.model.User;
import com.taskflow.repository.AttachmentRepository;
import com.taskflow.repository.CommentRepository;
import com.taskflow.repository.TaskRepository;
import com.taskflow.repository.TeamRepository;
import com.taskflow.security.UserPrincipal;
import com.taskflow.service.impl.NotificationService;
import com.taskflow.service.impl.TaskService;
import com.taskflow.service.impl.TeamService;
import com.taskflow.service.impl.UserService;
import com.taskflow.util.UserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("TaskService Unit Tests")
class TaskServiceTest {

    @Mock TaskRepository taskRepository;
    @Mock CommentRepository commentRepository;
    @Mock AttachmentRepository attachmentRepository;
    @Mock TeamRepository teamRepository;
    @Mock UserService userService;
    @Mock TeamService teamService;
    @Mock NotificationService notificationService;
    @Mock UserMapper userMapper;

    @InjectMocks TaskService taskService;

    private User creator;
    private UserPrincipal principal;
    private Task task;

    @BeforeEach
    void setUp() {
        creator = User.builder()
            .id(1L).username("alice").email("alice@example.com")
            .fullName("Alice Smith").role(User.Role.USER).build();

        principal = new UserPrincipal(creator);

        task = Task.builder()
            .id(10L)
            .title("Write unit tests")
            .description("Cover all services")
            .status(TaskStatus.TODO)
            .creator(creator)
            .build();
    }

    @Test
    @DisplayName("createTask() persists task and returns response")
    void createTask_withValidRequest_savesAndReturns() {
        CreateTaskRequest request = new CreateTaskRequest();
        request.setTitle("Fix login bug");

        when(userService.getUser(1L)).thenReturn(creator);
        when(taskRepository.save(any(Task.class))).thenAnswer(inv -> {
            Task t = inv.getArgument(0);
            t = Task.builder().id(99L).title(t.getTitle()).creator(creator)
                .status(TaskStatus.TODO).priority(t.getPriority()).build();
            return t;
        });
        when(commentRepository.countByTaskId(anyLong())).thenReturn(0L);
        when(attachmentRepository.countByTaskId(anyLong())).thenReturn(0L);
        when(userMapper.toResponse(creator)).thenReturn(null);

        TaskResponse response = taskService.createTask(principal, request);

        assertThat(response.getTitle()).isEqualTo("Fix login bug");
        assertThat(response.getStatus()).isEqualTo(TaskStatus.TODO);
        verify(taskRepository).save(any(Task.class));
    }

    @Test
    @DisplayName("updateTask() marks task COMPLETED and sets completedAt")
    void updateTask_withCompletedStatus_setsCompletedAt() {
        when(taskRepository.findById(10L)).thenReturn(Optional.of(task));
        when(teamRepository.isMember(anyLong(), anyLong())).thenReturn(false);
        when(taskRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(commentRepository.countByTaskId(anyLong())).thenReturn(0L);
        when(attachmentRepository.countByTaskId(anyLong())).thenReturn(0L);
        when(userMapper.toResponse(any())).thenReturn(null);

        UpdateTaskRequest req = new UpdateTaskRequest();
        req.setStatus(TaskStatus.COMPLETED);

        TaskResponse response = taskService.updateTask(10L, req, principal);

        assertThat(response.getStatus()).isEqualTo(TaskStatus.COMPLETED);
        assertThat(response.getCompletedAt()).isNotNull();
    }

    @Test
    @DisplayName("deleteTask() throws AccessDeniedException for non-creator")
    void deleteTask_byNonCreator_throwsAccessDenied() {
        User other = User.builder().id(99L).username("bob").email("bob@example.com")
            .role(User.Role.USER).build();
        UserPrincipal otherPrincipal = new UserPrincipal(other);

        when(taskRepository.findById(10L)).thenReturn(Optional.of(task));

        assertThatThrownBy(() -> taskService.deleteTask(10L, otherPrincipal))
            .isInstanceOf(AccessDeniedException.class);

        verify(taskRepository, never()).delete(any());
    }

    @Test
    @DisplayName("deleteTask() succeeds for task creator")
    void deleteTask_byCreator_deletesTask() {
        when(taskRepository.findById(10L)).thenReturn(Optional.of(task));

        taskService.deleteTask(10L, principal);

        verify(taskRepository).delete(task);
    }
}
