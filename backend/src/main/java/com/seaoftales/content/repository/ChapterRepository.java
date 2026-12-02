package com.seaoftales.content.repository;

import com.seaoftales.content.entity.Chapter;
import com.seaoftales.content.dto.PublicActivityChapterRow;
import com.seaoftales.content.dto.HomeChapterRow;
import com.seaoftales.content.dto.PublicUpdateRow;
import com.seaoftales.content.dto.PublicNovelChapterRow;
import com.seaoftales.content.dto.PublicChapterReaderRow;
import com.seaoftales.content.dto.ChapterListingRow;
import com.seaoftales.content.dto.AuthorChapterProgress;
import com.seaoftales.content.dto.AuthorChapterContribution;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Collection;
import java.util.List;

public interface ChapterRepository extends JpaRepository<Chapter, Long> {

    @Query(value = """
            SELECT new com.seaoftales.content.dto.AuthorChapterContribution(
                chapter.id, novel.id, novel.title, chapter.chapterNumber, source.title,
                chapter.state, source.createdAt, chapter.updatedAt)
            FROM Chapter chapter
            JOIN Novel novel ON novel.id = chapter.novelId
            JOIN ChapterSource source ON source.chapterId = chapter.id
            WHERE LOWER(novel.authorUsername) = LOWER(:authorUsername)
              AND source.origin = com.seaoftales.content.enums.ChapterOrigin.AUTHOR_SUBMISSION
            ORDER BY source.createdAt DESC, chapter.id DESC
            """,
            countQuery = """
            SELECT COUNT(chapter)
            FROM Chapter chapter
            JOIN Novel novel ON novel.id = chapter.novelId
            JOIN ChapterSource source ON source.chapterId = chapter.id
            WHERE LOWER(novel.authorUsername) = LOWER(:authorUsername)
              AND source.origin = com.seaoftales.content.enums.ChapterOrigin.AUTHOR_SUBMISSION
            """)
    Page<AuthorChapterContribution> findAuthorSubmissionsByCurrentAssignment(
            @Param("authorUsername") String authorUsername, Pageable pageable);

    @Query(value = """
            SELECT new com.seaoftales.content.dto.AuthorChapterProgress(
                chapter.id, chapter.novelId, chapter.chapterNumber, source.title,
                chapter.state, chapter.accessState, chapter.temporarilyUnavailable,
                chapter.createdAt, chapter.updatedAt)
            FROM Chapter chapter
            JOIN Novel novel ON novel.id = chapter.novelId
            JOIN ChapterSource source ON source.chapterId = chapter.id
            WHERE chapter.novelId = :novelId
              AND LOWER(novel.authorUsername) = LOWER(:authorUsername)
            ORDER BY chapter.createdAt DESC, chapter.id DESC
            """,
            countQuery = """
            SELECT COUNT(chapter)
            FROM Chapter chapter
            JOIN Novel novel ON novel.id = chapter.novelId
            JOIN ChapterSource source ON source.chapterId = chapter.id
            WHERE chapter.novelId = :novelId
              AND LOWER(novel.authorUsername) = LOWER(:authorUsername)
            """)
    Page<AuthorChapterProgress> findAuthorProgressByNovel(
            @Param("authorUsername") String authorUsername,
            @Param("novelId") Long novelId,
            Pageable pageable);

    @Query("""
            SELECT CASE WHEN COUNT(chapter) > 0 THEN true ELSE false END
            FROM Chapter chapter
            JOIN Novel novel ON novel.id = chapter.novelId
            JOIN ChapterEdition edition ON edition.chapterId = chapter.id
            WHERE chapter.id = :chapterId
                AND chapter.state = com.seaoftales.content.enums.ChapterState.EDITED
                AND chapter.accessState = com.seaoftales.content.enums.ChapterAccessState.RELEASED
                AND TRIM(edition.title) <> ''
                AND (chapter.temporarilyUnavailable = false OR chapter.temporarilyUnavailable IS NULL)
            """)
    boolean existsPublicChapterById(@Param("chapterId") Long chapterId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT chapter FROM Chapter chapter WHERE chapter.id = :chapterId")
    java.util.Optional<Chapter> findByIdForUpdate(@Param("chapterId") Long chapterId);

    @Query("""
            SELECT new com.seaoftales.content.dto.PublicActivityChapterRow(
                chapter.id, novel.id, novel.title, chapter.chapterNumber, edition.title, edition.content)
            FROM Chapter chapter
            JOIN Novel novel ON novel.id = chapter.novelId
            JOIN ChapterEdition edition ON edition.chapterId = chapter.id
            WHERE chapter.id IN :chapterIds
              AND chapter.state = com.seaoftales.content.enums.ChapterState.EDITED
              AND chapter.accessState = com.seaoftales.content.enums.ChapterAccessState.RELEASED
              AND TRIM(edition.title) <> ''
              AND (chapter.temporarilyUnavailable = false OR chapter.temporarilyUnavailable IS NULL)
            """)
    List<PublicActivityChapterRow> findPublicActivityRowsByChapterIdIn(@Param("chapterIds") Collection<Long> chapterIds);

    @Query("""
            SELECT new com.seaoftales.content.dto.PublicUpdateRow(
                c.id, c.novelId, n.title, n.coverImage, c.chapterNumber,
                 CASE WHEN c.state = com.seaoftales.content.enums.ChapterState.EDITED
                    AND edition.title IS NOT NULL AND edition.title <> ''
                    THEN edition.title ELSE source.title END,
                c.updatedAt,
                CASE
                    WHEN c.accessState IS NOT NULL THEN c.accessState
                    WHEN c.state = com.seaoftales.content.enums.ChapterState.EARLY_ACCESS_PAYWALL
                        THEN com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL
                    ELSE com.seaoftales.content.enums.ChapterAccessState.RELEASED
                END)
            FROM Chapter c
            JOIN Novel n ON n.id = c.novelId
            JOIN ChapterSource source ON source.chapterId = c.id
            JOIN ChapterEdition edition ON edition.chapterId = c.id
            WHERE (
                (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                    AND (c.accessState = com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL
                        OR c.accessState = com.seaoftales.content.enums.ChapterAccessState.RELEASED))
                OR (c.accessState IS NULL
                    AND (c.state = com.seaoftales.content.enums.ChapterState.EARLY_ACCESS_PAYWALL
                        OR c.state = com.seaoftales.content.enums.ChapterState.RELEASED))
            )
              AND TRIM(edition.title) <> ''
              AND (c.temporarilyUnavailable = false OR c.temporarilyUnavailable IS NULL)
            ORDER BY c.updatedAt DESC, c.id DESC
            """)
    Page<PublicUpdateRow> findPublicUpdates(Pageable pageable);

    boolean existsByNovelIdAndChapterNumber(Long novelId, String chapterNumber);

    List<Chapter> findByNovelIdOrderByChapterNumberAsc(Long novelId);

    @Query("""
            SELECT new com.seaoftales.content.dto.PublicNovelChapterRow(
                c.id, c.novelId, c.chapterNumber, edition.title, c.updatedAt)
            FROM Chapter c
            JOIN ChapterEdition edition ON edition.chapterId = c.id
            WHERE c.novelId = :novelId
                AND (
                    (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                        AND c.accessState = com.seaoftales.content.enums.ChapterAccessState.RELEASED)
                    OR (c.accessState IS NULL
                        AND c.state = com.seaoftales.content.enums.ChapterState.RELEASED)
                )
                AND TRIM(edition.title) <> ''
                AND (c.temporarilyUnavailable = false OR c.temporarilyUnavailable IS NULL)
            ORDER BY c.chapterNumber ASC, c.id ASC
            """)
    List<PublicNovelChapterRow> findPublicChaptersByNovelId(@Param("novelId") Long novelId);

    @Query("""
            SELECT new com.seaoftales.content.dto.ChapterListingRow(
                c.id, c.novelId, c.chapterNumber, edition.title, c.updatedAt, c.state, c.accessState, edition.content)
            FROM Chapter c JOIN ChapterEdition edition ON edition.chapterId=c.id
            WHERE c.novelId = :novelId
              AND (
                  (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                      AND (c.accessState = com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL
                          OR c.accessState = com.seaoftales.content.enums.ChapterAccessState.RELEASED))
                  OR (c.accessState IS NULL
                      AND (c.state = com.seaoftales.content.enums.ChapterState.EARLY_ACCESS_PAYWALL
                          OR c.state = com.seaoftales.content.enums.ChapterState.RELEASED))
              )
              AND (c.temporarilyUnavailable = false OR c.temporarilyUnavailable IS NULL)
              AND TRIM(edition.title)<>'' AND edition.content IS NOT NULL
            ORDER BY c.chapterNumber ASC
            """)
    List<ChapterListingRow> findPublicChapterListings(@Param("novelId") Long novelId);

    @Query("""
            SELECT new com.seaoftales.content.dto.PublicChapterReaderRow(
                c.id, c.novelId, c.chapterNumber, edition.title, edition.content, c.updatedAt)
            FROM Chapter c
            JOIN ChapterEdition edition ON edition.chapterId = c.id
            WHERE c.novelId = :novelId
                AND (
                    (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                        AND c.accessState = com.seaoftales.content.enums.ChapterAccessState.RELEASED)
                    OR (c.accessState IS NULL
                        AND c.state = com.seaoftales.content.enums.ChapterState.RELEASED)
                )
                AND TRIM(edition.title) <> ''
                AND (c.temporarilyUnavailable = false OR c.temporarilyUnavailable IS NULL)
            ORDER BY c.chapterNumber ASC, c.id ASC
            """)
    List<PublicChapterReaderRow> findPublicChapterReaderRowsByNovelId(@Param("novelId") Long novelId);

    @Query(value = """
            SELECT c.novelId
            FROM Chapter c
                JOIN ChapterSource source ON source.chapterId = c.id
                JOIN ChapterEdition edition ON edition.chapterId = c.id
            WHERE (
                (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                    AND (c.accessState = com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL
                        OR c.accessState = com.seaoftales.content.enums.ChapterAccessState.RELEASED))
                OR (c.accessState IS NULL
                    AND (c.state = com.seaoftales.content.enums.ChapterState.EARLY_ACCESS_PAYWALL
                        OR c.state = com.seaoftales.content.enums.ChapterState.RELEASED))
            )
                AND TRIM(edition.title) <> ''
                AND (c.temporarilyUnavailable = false OR c.temporarilyUnavailable IS NULL)
            GROUP BY c.novelId
            ORDER BY CASE
                WHEN MAX(CASE WHEN
                    (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                        AND c.accessState = com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL)
                    OR (c.accessState IS NULL
                        AND c.state = com.seaoftales.content.enums.ChapterState.EARLY_ACCESS_PAYWALL)
                    THEN 1 ELSE 0 END) > 0
                THEN MAX(CASE WHEN
                    (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                        AND c.accessState = com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL)
                    OR (c.accessState IS NULL
                        AND c.state = com.seaoftales.content.enums.ChapterState.EARLY_ACCESS_PAYWALL)
                    THEN c.updatedAt ELSE NULL END)
                ELSE MAX(c.updatedAt)
            END DESC, c.novelId ASC
            """, countQuery = """
            SELECT COUNT(DISTINCT c.novelId)
            FROM Chapter c
                JOIN ChapterSource source ON source.chapterId = c.id
                JOIN ChapterEdition edition ON edition.chapterId = c.id
            WHERE (
                (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                    AND (c.accessState = com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL
                        OR c.accessState = com.seaoftales.content.enums.ChapterAccessState.RELEASED))
                OR (c.accessState IS NULL
                    AND (c.state = com.seaoftales.content.enums.ChapterState.EARLY_ACCESS_PAYWALL
                        OR c.state = com.seaoftales.content.enums.ChapterState.RELEASED))
            )
                AND TRIM(edition.title) <> ''
                AND (c.temporarilyUnavailable = false OR c.temporarilyUnavailable IS NULL)
            """)
    Page<Long> findLatestNovelUpdateIds(Pageable pageable);

    @Query("""
            SELECT new com.seaoftales.content.dto.HomeChapterRow(
                c.id,
                c.novelId,
                c.chapterNumber,
                CASE WHEN c.state = com.seaoftales.content.enums.ChapterState.EDITED
                    AND edition.title IS NOT NULL AND edition.title <> ''
                    THEN edition.title ELSE source.title END,
                c.updatedAt,
                c.state,
                c.accessState,
                edition.content
            )
            FROM Chapter c
            JOIN ChapterSource source ON source.chapterId = c.id
            JOIN ChapterEdition edition ON edition.chapterId = c.id
            WHERE c.novelId = :novelId
              AND (
                  (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                      AND (c.accessState = com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL
                          OR c.accessState = com.seaoftales.content.enums.ChapterAccessState.RELEASED))
                  OR (c.accessState IS NULL
                      AND (c.state = com.seaoftales.content.enums.ChapterState.EARLY_ACCESS_PAYWALL
                          OR c.state = com.seaoftales.content.enums.ChapterState.RELEASED))
              )
              AND TRIM(edition.title) <> ''
              AND (c.temporarilyUnavailable = false OR c.temporarilyUnavailable IS NULL)
            ORDER BY CASE WHEN
                (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                    AND c.accessState = com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL)
                OR (c.accessState IS NULL
                    AND c.state = com.seaoftales.content.enums.ChapterState.EARLY_ACCESS_PAYWALL)
                THEN 0 ELSE 1 END ASC, c.updatedAt DESC, c.id DESC
            """)
    Page<HomeChapterRow> findHomeChaptersByNovelId(@Param("novelId") Long novelId, Pageable pageable);

    @Query("""
            SELECT new com.seaoftales.content.dto.HomeChapterRow(
                c.id, c.novelId, c.chapterNumber,
                CASE WHEN c.state = com.seaoftales.content.enums.ChapterState.EDITED
                    AND edition.title IS NOT NULL AND edition.title <> ''
                    THEN edition.title ELSE source.title END,
                c.updatedAt, c.state, c.accessState, edition.content)
            FROM Chapter c
            JOIN ChapterSource source ON source.chapterId = c.id
            JOIN ChapterEdition edition ON edition.chapterId = c.id
            WHERE c.novelId = :novelId
              AND (
                  (c.state = com.seaoftales.content.enums.ChapterState.EDITED
                      AND (c.accessState = com.seaoftales.content.enums.ChapterAccessState.EARLY_ACCESS_PAYWALL
                          OR c.accessState = com.seaoftales.content.enums.ChapterAccessState.RELEASED))
                  OR (c.accessState IS NULL
                      AND (c.state = com.seaoftales.content.enums.ChapterState.EARLY_ACCESS_PAYWALL
                          OR c.state = com.seaoftales.content.enums.ChapterState.RELEASED))
              )
              AND TRIM(edition.title) <> ''
              AND (c.temporarilyUnavailable = false OR c.temporarilyUnavailable IS NULL)
            ORDER BY c.updatedAt DESC, c.id DESC
            """)
    Page<HomeChapterRow> findRecentAvailableChaptersByNovelId(@Param("novelId") Long novelId, Pageable pageable);
}
