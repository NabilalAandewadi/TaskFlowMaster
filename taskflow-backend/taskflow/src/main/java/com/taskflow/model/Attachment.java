package com.taskflow.model;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

/**
 * Attachment entity for files uploaded to tasks.
 * Stores metadata; actual file bytes live on the filesystem / object store.
 */
@Entity
@Table(name = "attachments", indexes = {
    @Index(name = "idx_attachment_task", columnList = "task_id"),
    @Index(name = "idx_attachment_uploader", columnList = "uploader_id")
})
@EntityListeners(AuditingEntityListener.class)
@Getter @Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Attachment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Original file name as provided by the client */
    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    /** Server-side stored path / UUID-based name to avoid collisions */
    @Column(name = "stored_path", nullable = false)
    private String storedPath;

    @Column(name = "content_type", length = 100)
    private String contentType;

    @Column(name = "file_size")
    private Long fileSize;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "uploader_id", nullable = false)
    private User uploader;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
