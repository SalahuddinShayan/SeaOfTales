package com.seaoftales.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record AuthorChapterSubmissionRequest(
        @NotBlank(message = "챕터 번호를 입력해 주세요.")
        @Size(max = 100, message = "챕터 번호는 100자 이하여야 합니다.")
        @Pattern(regexp = "\\s*0*[1-9][0-9]*\\s*", message = "챕터 번호는 1 이상의 정수여야 합니다.")
        String chapterNumber,
        String title,
        @Size(max = 100_000, message = "Original chapter content must be 100,000 characters or fewer.")
        String content,
        String translationInstructions) {
}
