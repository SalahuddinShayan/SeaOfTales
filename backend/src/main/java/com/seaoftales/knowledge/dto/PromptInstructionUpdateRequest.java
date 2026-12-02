package com.seaoftales.knowledge.dto;

import com.seaoftales.content.enums.Language;
import com.seaoftales.knowledge.enums.PromptInstructionScope;

public record PromptInstructionUpdateRequest(
        PromptInstructionScope scope,
        Language language,
        Long novelId,
        String instruction,
        Integer priority,
        boolean enabled) {
}
