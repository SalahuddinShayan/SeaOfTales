package com.seaoftales.content.service;

import com.seaoftales.content.dto.PublicNovelResponse;
import com.seaoftales.content.dto.ChapterListingRow;
import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.math.BigDecimal;
import java.util.Comparator;

@Service
public class PublicNovelService {

    private final NovelRepository novelRepository;
    private final ChapterRepository chapterRepository;

    public PublicNovelService(NovelRepository novelRepository, ChapterRepository chapterRepository) {
        this.novelRepository = novelRepository;
        this.chapterRepository = chapterRepository;
    }

    public PublicNovelResponse getNovel(Long novelId) {
        Novel novel = novelRepository.findById(novelId)
                .orElseThrow(() -> new IllegalArgumentException("Novel not found."));
        String coverImage = novel.getCoverImage() == null || novel.getCoverImage().isBlank()
                ? null
                : "/api/novels/" + novel.getId() + "/cover";
        var chapterDetails = new ArrayList<PublicNovelResponse.ChapterDetails>();
        var listings = new ArrayList<>(chapterRepository.findPublicChapterListings(novelId));
        listings.sort(Comparator.comparing(ChapterListingRow::chapterNumber,
                        PublicNovelService::compareChapterNumbers).reversed()
                .thenComparing(ChapterListingRow::id, Comparator.reverseOrder()));
        for (var chapter : listings) {
            try {
                if (ChapterPricing.isWhitespaceOnly(chapter.title())) continue;
                ChapterPricing.characterCount(chapter.content());
                var accessState = ChapterAccessPolicy.accessStateFor(chapter.state(), chapter.accessState());
                if (accessState == null) continue;
                Long price = accessState == com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL
                        ? ChapterPricing.price(chapter.content()) : null;
                chapterDetails.add(new PublicNovelResponse.ChapterDetails(chapter.id(), chapter.novelId(),
                        chapter.chapterNumber(), chapter.title(), chapter.updatedAt(), accessState.name(), price));
            } catch (IllegalArgumentException | ArithmeticException invalidEdition) {
                // Malformed/incomplete finalized text is not advertised as readable or purchasable.
            }
        }
        return new PublicNovelResponse(
                new PublicNovelResponse.NovelDetails(
                        novel.getId(), novel.getTitle(), novel.getAuthorUsername(),
                        novel.getSourceLanguage().name(), novel.getDescription(), coverImage,
                        novel.getStatus().name()),
                chapterDetails);
    }

    private static int compareChapterNumbers(String left, String right) {
        try {
            return new BigDecimal(left).compareTo(new BigDecimal(right));
        } catch (NumberFormatException nonNumericChapterNumber) {
            return left.compareToIgnoreCase(right);
        }
    }
}
