package com.kb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ArticleRequest(
        @NotBlank(message = "Title must be between 3 and 200 characters")
        @Size(min = 3, max = 200, message = "Title must be between 3 and 200 characters")
        String title,

        @NotBlank(message = "Content must be at least 10 characters")
        @Size(min = 10, message = "Content must be at least 10 characters")
        String content) {
}
