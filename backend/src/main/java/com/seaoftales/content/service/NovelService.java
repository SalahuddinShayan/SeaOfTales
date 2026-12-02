package com.seaoftales.content.service;

import com.seaoftales.content.entity.Novel;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.content.enums.Language;
import com.seaoftales.content.enums.NovelStatus;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.storage.ImageStorageService;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class NovelService {

    private final NovelRepository novelRepository;
    private final ImageStorageService imageStorageService;
    private final UserRepository userRepository;

    public NovelService(
            NovelRepository novelRepository,
            ImageStorageService imageStorageService,
            UserRepository userRepository) {

        this.novelRepository = novelRepository;
        this.imageStorageService = imageStorageService;
        this.userRepository = userRepository;
    }

    public Novel createNovel(Novel novel, MultipartFile coverImage) throws IOException {

        if (coverImage != null && !coverImage.isEmpty()) {
            String imageReference = imageStorageService.store(coverImage);
            novel.setCoverImage(imageReference);
        }

        return novelRepository.save(novel);
    }

    public List<Novel> getAllNovels() {
        return novelRepository.findAll();
    }

    public Novel getNovel(Long novelId) {
        return novelRepository.findById(novelId)
                .orElseThrow(() -> new NoSuchElementException("Novel not found."));
    }

    public List<User> getAuthorsForAdmin() {
        return userRepository.findAllByRoleOrderByUsernameAsc(UserRole.AUTHOR);
    }

    @Transactional
    public Novel updateNovel(Long novelId, String title, String authorUsername, Language sourceLanguage,
                             String description, NovelStatus status, MultipartFile coverImage) throws IOException {
        Novel novel = getNovel(novelId);
        String normalizedTitle = title == null ? "" : title.strip();
        String normalizedAuthor = authorUsername == null ? "" : authorUsername.strip();
        if (normalizedTitle.isEmpty() || normalizedTitle.length() > 255) {
            throw new IllegalArgumentException("Title is required and must be 255 characters or fewer.");
        }
        if (sourceLanguage == null) throw new IllegalArgumentException("Source language is required.");
        if (status == null) throw new IllegalArgumentException("Novel status is required.");
        if (normalizedAuthor.isEmpty() || normalizedAuthor.length() > 50) {
            throw new IllegalArgumentException("Select a registered Author.");
        }

        User assignedAuthor = userRepository.findByUsernameIgnoreCase(normalizedAuthor)
                .filter(user -> user.getRole() == UserRole.AUTHOR)
                .orElseThrow(() -> new IllegalArgumentException("Select a registered Author."));
        boolean keepingCurrentAssignment = novel.getAuthorUsername().equalsIgnoreCase(assignedAuthor.getUsername());
        if (!assignedAuthor.isEnabled() && !keepingCurrentAssignment) {
            throw new IllegalArgumentException("Select an enabled registered Author.");
        }

        String previousCover = novel.getCoverImage();
        String replacementCover = coverImage == null || coverImage.isEmpty()
                ? null : imageStorageService.store(coverImage);
        novel.setTitle(normalizedTitle);
        novel.setAuthorUsername(assignedAuthor.getUsername());
        novel.setSourceLanguage(sourceLanguage);
        novel.setDescription(description);
        novel.setStatus(status);
        if (replacementCover != null) novel.setCoverImage(replacementCover);

        Novel saved;
        try {
            saved = novelRepository.saveAndFlush(novel);
        } catch (RuntimeException exception) {
            if (replacementCover != null) imageStorageService.delete(replacementCover);
            throw exception;
        }
        if (replacementCover != null && previousCover != null && !previousCover.equals(replacementCover)) {
            try {
                imageStorageService.delete(previousCover);
            } catch (RuntimeException ignored) {
                // The novel update is already persisted; a stale cover file does not invalidate it.
            }
        }
        return saved;
    }

    public Resource getCoverImage(Long novelId) {
        Novel novel = novelRepository.findById(novelId)
                .orElseThrow(() -> new NoSuchElementException("Novel not found."));
        return imageStorageService.load(novel.getCoverImage());
    }
}
