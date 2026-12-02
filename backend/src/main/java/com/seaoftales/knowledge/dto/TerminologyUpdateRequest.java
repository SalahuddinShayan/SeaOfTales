package com.seaoftales.knowledge.dto;

import com.seaoftales.content.enums.Language;
import com.seaoftales.knowledge.enums.NameStyle;
import com.seaoftales.knowledge.enums.TerminologyGender;
import com.seaoftales.knowledge.enums.TerminologyScope;
import com.seaoftales.knowledge.enums.TerminologyType;

public record TerminologyUpdateRequest(
        TerminologyScope scope,
        Language language,
        Long novelId,
        String sourceTerm,
        String translatedTerm,
        TerminologyType type,
        NameStyle nameStyle,
        TerminologyGender gender,
        String notes,
        boolean enabled) {
}
