package com.taskflow.service.impl;

import com.taskflow.dto.response.NotificationResponse;
import com.taskflow.model.Notification;
import com.taskflow.model.Notification.NotificationType;
import com.taskflow.model.User;
import com.taskflow.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists notifications and pushes them in real-time over WebSocket.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Creates a notification record and immediately pushes it to the recipient's
     * personal WebSocket queue (/user/{username}/queue/notifications).
     */
    @Async
    @Transactional
    public void sendNotification(User recipient, String title, String message,
                                  NotificationType type, Long referenceId) {
        Notification notification = Notification.builder()
            .recipient(recipient)
            .title(title)
            .message(message)
            .type(type)
            .referenceId(referenceId)
            .build();

        notificationRepository.save(notification);

        NotificationResponse response = toResponse(notification);
        // Push to the user's private queue
        messagingTemplate.convertAndSendToUser(
            recipient.getUsername(),
            "/queue/notifications",
            response
        );
        log.debug("Notification sent to {}: {}", recipient.getUsername(), title);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> getNotifications(Long userId, Pageable pageable) {
        return notificationRepository
            .findByRecipientIdOrderByCreatedAtDesc(userId, pageable)
            .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByRecipientIdAndReadFalse(userId);
    }

    @Transactional
    public void markAllAsRead(Long userId) {
        notificationRepository.markAllAsRead(userId);
    }

    @Transactional
    public void markAsRead(Long notificationId, Long userId) {
        notificationRepository.findById(notificationId).ifPresent(n -> {
            if (n.getRecipient().getId().equals(userId)) {
                n.setRead(true);
                notificationRepository.save(n);
            }
        });
    }

    // -------------------------------------------------------------- mapper
    private NotificationResponse toResponse(Notification n) {
        return NotificationResponse.builder()
            .id(n.getId())
            .title(n.getTitle())
            .message(n.getMessage())
            .type(n.getType().name())
            .referenceId(n.getReferenceId())
            .read(n.isRead())
            .createdAt(n.getCreatedAt())
            .build();
    }
}
