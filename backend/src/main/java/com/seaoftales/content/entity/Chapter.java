package com.seaoftales.content.entity;

import com.seaoftales.content.enums.ChapterState;
import com.seaoftales.content.enums.ChapterAccessState;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.Instant;

@Entity
@Table(name = "chapters", uniqueConstraints = {
        @UniqueConstraint(name = "uk_chapters_novel_number", columnNames = {"novel_id", "chapter_number"})
})
public class Chapter {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long novelId;

    @Column(nullable = false, length = 100)
    private String chapterNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ChapterState state;

    // Nullable for legacy rows. Null is intentionally non-public until reviewed/migrated.
    @Enumerated(EnumType.STRING)
    @Column(length = 30)
    private ChapterAccessState accessState;

    // Nullable for rows created before the temporary-unpublishing feature; null means available.
    @Column(name = "temporarily_unavailable")
    private Boolean temporarilyUnavailable;

    @Column(name = "unavailability_reason", length = 500)
    private String unavailabilityReason;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private Instant updatedAt;

    public Chapter() {
    }

    public Long getId() {
        return id;
    }

    public Long getNovelId() {
        return novelId;
    }

    public void setNovelId(Long novelId) {
        this.novelId = novelId;
    }

    public String getChapterNumber() {
        return chapterNumber;
    }

    public void setChapterNumber(String chapterNumber) {
        this.chapterNumber = chapterNumber;
    }

    public ChapterState getState() {
        return state;
    }

    public void setState(ChapterState state) {
        this.state = state;
    }

    public ChapterAccessState getAccessState() {
        return accessState;
    }

    public void setAccessState(ChapterAccessState accessState) {
        this.accessState = accessState;
    }

    public boolean isTemporarilyUnavailable() { return Boolean.TRUE.equals(temporarilyUnavailable); }
    public void setTemporarilyUnavailable(boolean temporarilyUnavailable) { this.temporarilyUnavailable = temporarilyUnavailable; }
    public String getUnavailabilityReason() { return unavailabilityReason; }
    public void setUnavailabilityReason(String unavailabilityReason) { this.unavailabilityReason = unavailabilityReason; }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
