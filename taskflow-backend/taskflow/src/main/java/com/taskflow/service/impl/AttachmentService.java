package com.taskflow.service.impl;

import com.taskflow.dto.response.AttachmentResponse;
import com.taskflow.exception.AccessDeniedException;
import com.taskflow.exception.BadRequestException;
import com.taskflow.exception.ResourceNotFoundException;
import com.taskflow.model.Attachment;
import com.taskflow.model.Task;
import com.taskflow.model.User;
import com.taskflow.repository.AttachmentRepository;
import com.taskflow.security.UserPrincipal;
import com.taskflow.util.UserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Handles file uploads and downloads for task attachments.
 * Files are stored on the local filesystem under {@code app.upload.dir}.
 * In production, replace with S3 / GCS integration.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AttachmentService {

    private final AttachmentRepository attachmentRepository;
    private final TaskService taskService;
    private final UserService userService;
    private final UserMapper userMapper;

    @Value("${app.upload.dir}")
    private String uploadDir;

    @Transactional
    public AttachmentResponse uploadAttachment(Long taskId, MultipartFile file,
                                                UserPrincipal principal) {
        if (file.isEmpty()) throw new BadRequestException("File must not be empty");

        Task task = taskService.getTaskById(taskId);
        User uploader = userService.getUser(principal.getId());

        String storedName = UUID.randomUUID() + "_" + sanitize(file.getOriginalFilename());
        Path targetDir = Paths.get(uploadDir, "tasks", taskId.toString());

        try {
            Files.createDirectories(targetDir);
            Files.copy(file.getInputStream(), targetDir.resolve(storedName),
                StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            log.error("Failed to store file {}", storedName, e);
            throw new BadRequestException("Could not store the file. Please try again.");
        }

        Attachment attachment = Attachment.builder()
            .fileName(file.getOriginalFilename())
            .storedPath(targetDir.resolve(storedName).toString())
            .contentType(file.getContentType())
            .fileSize(file.getSize())
            .task(task)
            .uploader(uploader)
            .build();

        return toResponse(attachmentRepository.save(attachment));
    }

    @Transactional(readOnly = true)
    public List<AttachmentResponse> getAttachments(Long taskId) {
        return attachmentRepository.findByTaskIdOrderByCreatedAtDesc(taskId)
            .stream().map(this::toResponse).collect(Collectors.toList());
    }

    public Resource downloadAttachment(Long attachmentId, UserPrincipal principal) {
        Attachment attachment = getAttachment(attachmentId);
        try {
            Resource resource = new UrlResource(Paths.get(attachment.getStoredPath()).toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new BadRequestException("File not found or not readable");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new BadRequestException("Invalid file path");
        }
    }

    @Transactional
    public void deleteAttachment(Long attachmentId, UserPrincipal principal) {
        Attachment attachment = getAttachment(attachmentId);
        if (!attachment.getUploader().getId().equals(principal.getId())) {
            throw new AccessDeniedException("Only the uploader can delete this attachment");
        }
        try {
            Files.deleteIfExists(Paths.get(attachment.getStoredPath()));
        } catch (IOException e) {
            log.warn("Could not delete file: {}", attachment.getStoredPath());
        }
        attachmentRepository.delete(attachment);
    }

    // ------------------------------------------------------------------ helpers
    private Attachment getAttachment(Long id) {
        return attachmentRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Attachment", id));
    }

    private String sanitize(String name) {
        if (name == null) return "file";
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }

    private AttachmentResponse toResponse(Attachment a) {
        return AttachmentResponse.builder()
            .id(a.getId())
            .fileName(a.getFileName())
            .contentType(a.getContentType())
            .fileSize(a.getFileSize())
            .downloadUrl("/api/attachments/" + a.getId() + "/download")
            .uploader(userMapper.toResponse(a.getUploader()))
            .taskId(a.getTask().getId())
            .createdAt(a.getCreatedAt())
            .build();
    }
}
