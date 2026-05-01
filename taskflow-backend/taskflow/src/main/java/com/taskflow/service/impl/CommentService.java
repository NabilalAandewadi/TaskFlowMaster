package com.taskflow.service.impl;

import com.taskflow.dto.request.CommentRequest;
import com.taskflow.dto.response.CommentResponse;
import com.taskflow.exception.AccessDeniedException;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.model.Comment;
import com.taskflow.model.Notification.NotificationType;
import com.taskflow.model.Task;
import com.taskflow.model.User;
import com.taskflow.repository.CommentRepository;
import com.taskflow.security.UserPrincipal;
import com.taskflow.util.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Task comment management: add, edit, delete, list.
 */
@Service
@RequiredArgsConstructor
public class CommentService {

    private final CommentRepository commentRepository;
    private final TaskService taskService;
    private final UserService userService;
    private final NotificationService notificationService;
    private final UserMapper userMapper;

    @Transactional
    public CommentResponse addComment(Long taskId, CommentRequest request,
                                       UserPrincipal principal) {
        Task task = taskService.getTaskById(taskId);
        User author = userService.getUser(principal.getId());

        Comment comment = Comment.builder()
            .content(request.getContent())
            .task(task)
            .author(author)
            .build();
        commentRepository.save(comment);

        // Notify task assignee (if different from commenter)
        if (task.getAssignee() != null && !task.getAssignee().getId().equals(principal.getId())) {
            notificationService.sendNotification(
                task.getAssignee(),
                "New comment",
                author.getFullName() + " commented on "" + task.getTitle() + """,
                NotificationType.COMMENT_ADDED,
                task.getId()
            );
        }

        return toResponse(comment);
    }

    @Transactional(readOnly = true)
    public Page<CommentResponse> getComments(Long taskId, Pageable pageable) {
        return commentRepository.findByTaskIdOrderByCreatedAtAsc(taskId, pageable)
            .map(this::toResponse);
    }

    @Transactional
    public CommentResponse updateComment(Long commentId, CommentRequest request,
                                          UserPrincipal principal) {
        Comment comment = getComment(commentId);
        requireAuthor(comment, principal.getId());
        comment.setContent(request.getContent());
        comment.setEdited(true);
        return toResponse(commentRepository.save(comment));
    }

    @Transactional
    public void deleteComment(Long commentId, UserPrincipal principal) {
        Comment comment = getComment(commentId);
        requireAuthor(comment, principal.getId());
        commentRepository.delete(comment);
    }

    // ------------------------------------------------------------------ helpers
    private Comment getComment(Long id) {
        return commentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Comment", id));
    }

    private void requireAuthor(Comment comment, Long userId) {
        if (!comment.getAuthor().getId().equals(userId)) {
            throw new AccessDeniedException("You can only modify your own comments");
        }
    }

    private CommentResponse toResponse(Comment c) {
        return CommentResponse.builder()
            .id(c.getId())
            .content(c.getContent())
            .edited(c.isEdited())
            .author(userMapper.toResponse(c.getAuthor()))
            .taskId(c.getTask().getId())
            .createdAt(c.getCreatedAt())
            .updatedAt(c.getUpdatedAt())
            .build();
    }
}
