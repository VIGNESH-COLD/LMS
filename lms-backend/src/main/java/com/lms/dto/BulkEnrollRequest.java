package com.lms.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record BulkEnrollRequest(
        @NotNull(message = "courseId is required") Long courseId,
        @NotEmpty(message = "studentIds is required") List<@NotNull(message = "Student ID must not be null") Long> studentIds
) {
}
