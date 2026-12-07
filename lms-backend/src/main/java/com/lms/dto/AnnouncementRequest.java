package com.lms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AnnouncementRequest(
        @NotBlank(message = "Title is required") String title,
        @NotBlank(message = "Content is required") String content,
        @Pattern(regexp = "HIGH|MEDIUM|LOW", message = "Priority must be HIGH, MEDIUM, or LOW") String priority,
        @Pattern(regexp = "ALL|STUDENT|INSTRUCTOR", message = "Target role must be ALL, STUDENT, or INSTRUCTOR") String targetRole
) {
    public AnnouncementRequest {
        title = title != null ? title.trim() : null;
        content = content != null ? content.trim() : null;
        priority = (priority == null || priority.isBlank()) ? "MEDIUM" : priority.trim().toUpperCase();
        targetRole = (targetRole == null || targetRole.isBlank()) ? "ALL" : targetRole.trim().toUpperCase();
    }
}
