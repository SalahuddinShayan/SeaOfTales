package com.seaoftales.content.service;

import com.seaoftales.content.dto.HomeChapterRow;
import com.seaoftales.content.dto.PublicHomeResponse;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class PublicHomeService {

    private static final int FEATURED_LIMIT = 5;
    private static final int POPULAR_LIMIT = 4;
    private static final int LATEST_NOVEL_LIMIT = 10;

    private final NovelRepository novelRepository;
    private final ChapterRepository chapterRepository;

    public PublicHomeService(NovelRepository novelRepository, ChapterRepository chapterRepository) {
        this.novelRepository = novelRepository;
        this.chapterRepository = chapterRepository;
    }

    public PublicHomeResponse getHome() {
        return new PublicHomeResponse(featuredNovels(), popularNovels(), latestUpdates());
    }

    private List<PublicHomeResponse.NovelCard> featuredNovels() {
        List<Novel> novels = new ArrayList<>(novelRepository.findAll());
        Collections.shuffle(novels);
        return novels.stream()
                .limit(FEATURED_LIMIT)
                .map(this::toNovelCard)
                .toList();
    }

    private List<PublicHomeResponse.PopularNovel> popularNovels() {
        return novelRepository.findAllByOrderByCreatedAtAscIdAsc().stream()
                .limit(POPULAR_LIMIT)
                .map(novel -> {
                    List<HomeChapterRow> chapters = recentChapters(novel.getId(), 1);
                    PublicHomeResponse.ChapterSummary latestChapter = chapters.isEmpty()
                            ? null
                            : toChapterSummary(chapters.getFirst());
                    return new PublicHomeResponse.PopularNovel(toNovelCard(novel), latestChapter);
                })
                .toList();
    }

    private List<PublicHomeResponse.NovelUpdate> latestUpdates() {
        List<PublicHomeResponse.NovelUpdate> latestUpdates = new ArrayList<>();
        for (int page = 0; ; page++) {
            var updates = chapterRepository.findLatestNovelUpdateIds(PageRequest.of(page, LATEST_NOVEL_LIMIT));
            Map<Long, Novel> novelsById = novelRepository.findAllById(updates.getContent()).stream()
                    .collect(Collectors.toMap(Novel::getId, Function.identity()));
            for (Long novelId : updates.getContent()) {
                Novel novel = novelsById.get(novelId);
                if (novel == null) continue;
                List<HomeChapterRow> selected = recentChapters(novel.getId(), 1);
                if (selected.isEmpty()) continue;
                HomeChapterRow chapter = selected.getFirst();
                latestUpdates.add(new PublicHomeResponse.NovelUpdate(
                        toNovelCard(novel),
                        chapter.updatedAt(),
                        List.of(toChapterSummary(chapter))));
                if (latestUpdates.size() == LATEST_NOVEL_LIMIT) return latestUpdates;
            }
            if (!updates.hasNext()) return latestUpdates;
        }
    }

    private List<HomeChapterRow> recentChapters(Long novelId, int limit) {
        List<HomeChapterRow> visible = new ArrayList<>();
        for (int page = 0; ; page++) {
            var batch = chapterRepository.findHomeChaptersByNovelId(novelId, PageRequest.of(page, Math.max(10, limit)));
            for (HomeChapterRow row : batch.getContent()) {
                if (hasVisibleContent(row)) visible.add(row);
                if (visible.size() == limit) return visible;
            }
            if (!batch.hasNext()) return visible;
        }
    }

    private boolean hasVisibleContent(HomeChapterRow row) {
        if (ChapterPricing.isWhitespaceOnly(row.title())) return false;
        try { ChapterPricing.characterCount(row.content()); return true; }
        catch (IllegalArgumentException invalid) { return false; }
    }

    private PublicHomeResponse.NovelCard toNovelCard(Novel novel) {
        String coverImage = novel.getCoverImage() == null || novel.getCoverImage().isBlank()
                ? null
                : "/api/novels/" + novel.getId() + "/cover";
        return new PublicHomeResponse.NovelCard(
                novel.getId(),
                novel.getTitle(),
                novel.getStatus().name(),
                novel.getSourceLanguage().name(),
                novel.getDescription(),
                coverImage);
    }

    private PublicHomeResponse.ChapterSummary toChapterSummary(HomeChapterRow chapter) {
        var accessState = ChapterAccessPolicy.accessStateFor(chapter.state(), chapter.accessState());
        Long price = accessState == com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL
                ? ChapterPricing.price(chapter.content()) : null;
        return new PublicHomeResponse.ChapterSummary(chapter.id(), chapter.novelId(), chapter.chapterNumber(),
                chapter.title(), chapter.updatedAt(), accessState.name(), price);
    }
}
