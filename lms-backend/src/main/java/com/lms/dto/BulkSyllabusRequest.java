package com.lms.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record BulkSyllabusRequest(
        @NotNull(message = "courseId is required") Long courseId,
        @NotEmpty(message = "items must not be empty") List<@NotNull(message = "Syllabus item must not be null") @Valid SyllabusItemInput> items
) {
    public record SyllabusItemInput(
            @NotBlank(message = "topic is required") String topic,
            String description,
            Integer orderIndex
    ) {
    }
}
