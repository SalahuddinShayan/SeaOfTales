package com.seaoftales.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AuthorChapterSubmissionRequest(
        @NotBlank(message = "Chapter number is required.")
        @Size(max = 100, message = "Chapter number must be 100 characters or fewer.")
        @Pattern(regexp = "\\s*0*[1-9][0-9]*\\s*", message = "Chapter number must be a positive integer.")
        String chapterNumber,
        @NotBlank(message = "Chapter title is required.")
        @Size(max = 255, message = "Chapter title must be 255 characters or fewer.")
        String title,
        @NotBlank(message = "Source content is required.")
        @Size(max = 100_000, message = "Original chapter content must be 100,000 characters or fewer.")
        String content,
        @Size(max = 4000, message = "Translation instructions must be 4,000 characters or fewer.")
        String translationInstructions) {
}
