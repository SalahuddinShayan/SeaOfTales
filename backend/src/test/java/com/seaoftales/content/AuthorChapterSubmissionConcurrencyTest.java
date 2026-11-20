package com.seaoftales.content;

import com.seaoftales.content.dto.AuthorChapterSubmissionRequest;
import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.ChapterSourceRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.service.AuthorPortalService;
import com.seaoftales.content.service.DuplicateChapterException;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class AuthorChapterSubmissionConcurrencyTest {
    @Autowired private AuthorPortalService portal;
    @Autowired private UserRepository users;
    @Autowired private NovelRepository novels;
    @Autowired private ChapterRepository chapters;
    @Autowired private ChapterSourceRepository sources;

    private String username;
    private Novel novel;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        username = "portal_concurrent_" + suffix;
        User author = new User();
        author.setUsername(username);
        author.setEmail(username + "@example.test");
        author.setPasswordHash("test-hash");
        author.setRole(UserRole.AUTHOR);
        users.saveAndFlush(author);

        novel = new Novel();
        novel.setAuthorUsername(username);
        novel.setTitle("Concurrent submission fixture");
        novel.setSourceLanguage(Language.JAPANESE);
        novel.setStatus(NovelStatus.ONGOING);
        novel = novels.saveAndFlush(novel);

    }

    @AfterEach
    void cleanUpFixture() {
        if (novel == null || novel.getId() == null) return;
        var fixtureChapters = chapters.findByNovelIdOrderByChapterNumberAsc(novel.getId());
        for (Chapter chapter : fixtureChapters) {
            sources.findByChapterId(chapter.getId()).ifPresent(sources::delete);
        }
        chapters.deleteAll(fixtureChapters);
        novels.deleteById(novel.getId());
        users.findByUsername(username).ifPresent(users::delete);
    }

    @Test
    void simultaneousSubmissionsForSameNovelAndChapterCreateExactlyOneChapter() throws Exception {
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            var first = CompletableFuture.supplyAsync(() -> submitAfterBarrier(ready, start), executor);
            var second = CompletableFuture.supplyAsync(() -> submitAfterBarrier(ready, start), executor);
            assertTrue(ready.await(10, TimeUnit.SECONDS), "both submissions should reach the start barrier");
            start.countDown();

            var outcomes = java.util.List.of(first.get(20, TimeUnit.SECONDS), second.get(20, TimeUnit.SECONDS));
            assertEquals(1, outcomes.stream().filter(Outcome::created).count());
            assertEquals(1, outcomes.stream().filter(Outcome::duplicate).count());

            var persisted = chapters.findByNovelIdOrderByChapterNumberAsc(novel.getId());
            assertEquals(1, persisted.size());
            assertEquals("77", persisted.getFirst().getChapterNumber());
            assertTrue(sources.findByChapterId(persisted.getFirst().getId()).isPresent());
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private Outcome submitAfterBarrier(CountDownLatch ready, CountDownLatch start) {
        ready.countDown();
        try {
            if (!start.await(10, TimeUnit.SECONDS)) return new Outcome(false, false);
            portal.submitChapter(username, novel.getId(), new AuthorChapterSubmissionRequest(
                    "77", "Concurrent title", "Already-published source", null));
            return new Outcome(true, false);
        } catch (DuplicateChapterException exception) {
            return new Outcome(false, true);
        } catch (Exception exception) {
            throw new IllegalStateException("Unexpected concurrent submission failure", exception);
        }
    }

    private record Outcome(boolean created, boolean duplicate) { }
}
