package com.seaoftales.content.entity;

import com.seaoftales.content.enums.ChapterOrigin;
import jakarta.persistence.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;

@Entity
@Table(name = "chapter_sources")
public class ChapterSource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long chapterId;

    @Column(nullable = false, length = 255)
    private String title;

    @Lob
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String content;

    @Column(name = "translation_instructions", length = 4000)
    private String translationInstructions;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ChapterOrigin origin = ChapterOrigin.LEGACY_UNKNOWN;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public ChapterSource() {
    }

    public Long getId() {
        return id;
    }

    public Long getChapterId() {
        return chapterId;
    }

    public void setChapterId(Long chapterId) {
        this.chapterId = chapterId;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getTranslationInstructions() {
        return translationInstructions;
    }

    public void setTranslationInstructions(String translationInstructions) {
        this.translationInstructions = translationInstructions;
    }

    public ChapterOrigin getOrigin() {
        return origin;
    }

    public void setOrigin(ChapterOrigin origin) {
        this.origin = origin;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
