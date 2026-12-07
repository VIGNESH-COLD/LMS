package com.lms.dto;

import com.lms.model.Event;

import java.time.LocalDateTime;

public record EventResponse(
        Long id,
        String title,
        String description,
        LocalDateTime eventDate,
        String location,
        String type,
        String createdBy,
        Long createdById
) {
    public static EventResponse from(Event e) {
        return new EventResponse(
                e.getId(),
                e.getTitle(),
                e.getDescription(),
                e.getEventDate(),
                e.getLocation(),
                e.getType(),
                e.getCreatedBy() != null ? e.getCreatedBy().getName() : null,
                e.getCreatedBy() != null ? e.getCreatedBy().getId() : null
        );
    }
}
