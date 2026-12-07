package com.lms.dto;

import jakarta.validation.constraints.NotBlank;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public record EventRequest(
        @NotBlank(message = "Title is required") String title,
        String description,
        @NotBlank(message = "eventDate is required") String eventDate,
        String location,
        String type
) {
    public EventRequest {
        title = title != null ? title.trim() : null;
        description = description != null ? description : "";
        eventDate = eventDate != null ? eventDate.trim() : null;
        location = location != null ? location : "";
        type = (type == null || type.isBlank()) ? "EVENT" : type.trim().toUpperCase();
    }

    public LocalDateTime parsedEventDate() {
        if (eventDate == null || eventDate.isBlank()) {
            throw new IllegalArgumentException("Invalid eventDate format");
        }
        try {
            return eventDate.length() == 10
                    ? LocalDateTime.parse(eventDate + "T00:00:00")
                    : LocalDateTime.parse(eventDate);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid eventDate format");
        }
    }
}
