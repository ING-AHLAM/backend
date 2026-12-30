package com.example.backend.task;

import jakarta.validation.constraints.Size;

public record TaskUpdateRequest(
        @Size(max = 200, message = "Title must contain at most 200 characters")
        String title,
        Boolean completed
) {
}
