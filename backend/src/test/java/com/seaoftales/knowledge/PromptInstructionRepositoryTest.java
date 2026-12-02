package com.seaoftales.knowledge;

import com.seaoftales.content.enums.Language;
import com.seaoftales.content.entity.ChapterSource;
import com.seaoftales.content.service.PromptBuilder;
import com.seaoftales.knowledge.entity.PromptInstruction;
import com.seaoftales.knowledge.dto.PromptInstructionUpdateRequest;
import com.seaoftales.knowledge.enums.PromptInstructionScope;
import com.seaoftales.knowledge.repository.PromptInstructionRepository;
import com.seaoftales.knowledge.service.PromptInstructionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:prompt_instruction_repository_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class PromptInstructionRepositoryTest {
    @Autowired private PromptInstructionRepository repository;
    @Autowired private PromptInstructionService service;

    @Test
    void effectiveInstructionsSelectAllApplicableScopesByPriorityThenIdAndHonorEnabledState() {
        PromptInstruction global = save(PromptInstructionScope.GLOBAL, null, null, "global", 10, true);
        PromptInstruction language = save(PromptInstructionScope.LANGUAGE, Language.JAPANESE, null, "language", 0, true);
        PromptInstruction novel = save(PromptInstructionScope.NOVEL, null, 50L, "novel", 0, true);
        save(PromptInstructionScope.GLOBAL, null, null, "disabled", 0, false);
        save(PromptInstructionScope.LANGUAGE, Language.KOREAN, null, "other language", 0, true);

        List<PromptInstruction> effective = repository.findEffective(Language.JAPANESE, 50L);
        assertEquals(List.of(language.getId(), novel.getId(), global.getId()),
                effective.stream().map(PromptInstruction::getId).toList());
        ChapterSource source = new ChapterSource();
        source.setTitle("Chapter");
        source.setContent("Source text");
        String prompt = new PromptBuilder().build(source, effective, List.of());
        assertTrue(prompt.indexOf("language") < prompt.indexOf("novel"));
        assertTrue(prompt.indexOf("novel") < prompt.indexOf("global"));

        service.update(language.getId(), new PromptInstructionUpdateRequest(
                PromptInstructionScope.LANGUAGE, Language.JAPANESE, null, "updated language", 0, false));
        assertEquals(List.of(novel.getId(), global.getId()),
                repository.findEffective(Language.JAPANESE, 50L).stream().map(PromptInstruction::getId).toList());

        service.update(language.getId(), new PromptInstructionUpdateRequest(
                PromptInstructionScope.LANGUAGE, Language.JAPANESE, null, "updated language", 0, true));
        List<PromptInstruction> reenabled = repository.findEffective(Language.JAPANESE, 50L);
        assertEquals(List.of(language.getId(), novel.getId(), global.getId()), reenabled.stream().map(PromptInstruction::getId).toList());
        String updatedPrompt = new PromptBuilder().build(source, reenabled, List.of());
        assertTrue(updatedPrompt.contains("updated language"));
        assertTrue(!updatedPrompt.contains("[TRANSLATION INSTRUCTIONS]\n\nlanguage\n"));
    }

    private PromptInstruction save(PromptInstructionScope scope, Language language, Long novelId,
                                   String value, int priority, boolean enabled) {
        PromptInstruction instruction = new PromptInstruction();
        instruction.setScope(scope);
        instruction.setLanguage(language);
        instruction.setNovelId(novelId);
        instruction.setInstruction(value);
        instruction.setPriority(priority);
        instruction.setEnabled(enabled);
        return repository.saveAndFlush(instruction);
    }
}
