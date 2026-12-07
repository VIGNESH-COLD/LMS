package com.lms.dto;

import com.lms.model.Announcement;

import java.time.LocalDateTime;

public record AnnouncementResponse(
        Long id,
        String title,
        String content,
        String priority,
        String targetRole,
        String createdBy,
        Long createdById,
        LocalDateTime createdAt
) {
    public static AnnouncementResponse from(Announcement a) {
        return new AnnouncementResponse(
                a.getId(),
                a.getTitle(),
                a.getContent(),
                a.getPriority(),
                a.getTargetRole(),
                a.getCreatedBy() != null ? a.getCreatedBy().getName() : null,
                a.getCreatedBy() != null ? a.getCreatedBy().getId() : null,
                a.getCreatedAt()
        );
    }
}
