package com.taskflow.controller;

import com.taskflow.dto.response.ApiResponse;
import com.taskflow.dto.response.AttachmentResponse;
import com.taskflow.model.Attachment;
import com.taskflow.security.UserPrincipal;
import com.taskflow.service.impl.AttachmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequiredArgsConstructor
@Tag(name = "Attachments", description = "File attachments for tasks")
@SecurityRequirement(name = "bearerAuth")
public class AttachmentController {

    private final AttachmentService attachmentService;

    @PostMapping("/api/tasks/{taskId}/attachments")
    @Operation(summary = "Upload a file attachment to a task")
    public ResponseEntity<ApiResponse<AttachmentResponse>> upload(
            @PathVariable Long taskId,
            @RequestParam("file") MultipartFile file,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(ApiResponse.success("File uploaded",
                attachmentService.uploadAttachment(taskId, file, principal)));
    }

    @GetMapping("/api/tasks/{taskId}/attachments")
    @Operation(summary = "List attachments for a task")
    public ResponseEntity<ApiResponse<List<AttachmentResponse>>> list(@PathVariable Long taskId) {
        return ResponseEntity.ok(
            ApiResponse.success(attachmentService.getAttachments(taskId)));
    }

    @GetMapping("/api/attachments/{id}/download")
    @Operation(summary = "Download an attachment")
    public ResponseEntity<Resource> download(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        Resource resource = attachmentService.downloadAttachment(id, principal);
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION,
                "attachment; filename=\"" + resource.getFilename() + "\"")
            .contentType(MediaType.APPLICATION_OCTET_STREAM)
            .body(resource);
    }

    @DeleteMapping("/api/attachments/{id}")
    @Operation(summary = "Delete an attachment (uploader only)")
    public ResponseEntity<ApiResponse<Void>> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        attachmentService.deleteAttachment(id, principal);
        return ResponseEntity.ok(ApiResponse.success("Attachment deleted", null));
    }
}
