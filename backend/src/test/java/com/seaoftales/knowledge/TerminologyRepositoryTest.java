package com.seaoftales.knowledge;

import com.seaoftales.content.enums.Language;
import com.seaoftales.knowledge.entity.Terminology;
import com.seaoftales.knowledge.enums.TerminologyScope;
import com.seaoftales.knowledge.enums.TerminologyType;
import com.seaoftales.knowledge.repository.TerminologyRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:terminology_repository_test;MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.flyway.enabled=false"
})
class TerminologyRepositoryTest {
    @Autowired private TerminologyRepository repository;

    @Test
    void effectiveTermsExcludeDisabledEntriesAndEnabledNovelTermsOverrideLanguageTerms() {
        repository.save(entry(TerminologyScope.LANGUAGE, null, "Enabled language", "A", true));
        repository.save(entry(TerminologyScope.LANGUAGE, null, "Disabled language", "B", false));
        repository.save(entry(TerminologyScope.LANGUAGE, null, "Shared source", "Language version", true));
        repository.save(entry(TerminologyScope.NOVEL, 52L, "Shared source", "Novel version", true));
        repository.save(entry(TerminologyScope.LANGUAGE, null, "Preserved source", "Language value", true));
        repository.save(entry(TerminologyScope.NOVEL, 52L, "Preserved source", "Disabled novel value", false));

        List<Terminology> effective = repository.findEffectiveByLanguageAndNovel(Language.JAPANESE, 52L);

        assertEquals(List.of("Enabled language", "Shared source", "Preserved source"),
                effective.stream().map(Terminology::getSourceTerm).toList());
        assertEquals(List.of("A", "Novel version", "Language value"),
                effective.stream().map(Terminology::getTranslatedTerm).toList());
    }

    private Terminology entry(TerminologyScope scope, Long novelId, String source, String translated, boolean enabled) {
        Terminology entry = new Terminology();
        entry.setScope(scope);
        entry.setLanguage(scope == TerminologyScope.LANGUAGE ? Language.JAPANESE : null);
        entry.setNovelId(novelId);
        entry.setSourceTerm(source);
        entry.setTranslatedTerm(translated);
        entry.setType(TerminologyType.OTHER);
        entry.setEnabled(enabled);
        return repository.save(entry);
    }
}
