package com.seaoftales.identity.service;

import com.seaoftales.content.repository.ChapterRepository;
import com.seaoftales.content.repository.NovelRepository;
import com.seaoftales.identity.dto.AdminPeopleDtos;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.NoSuchElementException;

@Service
public class AdminPeopleService {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort USER_ORDER = Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"));

    private final UserRepository users;
    private final NovelRepository novels;
    private final ChapterRepository chapters;

    public AdminPeopleService(UserRepository users, NovelRepository novels, ChapterRepository chapters) {
        this.users = users;
        this.novels = novels;
        this.chapters = chapters;
    }

    @Transactional(readOnly = true)
    public AdminPeopleDtos.PageResponse<AdminPeopleDtos.UserSummary> list(String search, int page, int size) {
        validatePage(page, size);
        String query = search == null ? "" : search.strip();
        if (query.length() > 100) throw new IllegalArgumentException("Search must be 100 characters or fewer.");
        PageRequest request = PageRequest.of(page, size, USER_ORDER);
        Page<User> result = query.isEmpty()
                ? users.findAllByOrderByCreatedAtDescIdDesc(request)
                : users.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(query, query, request);
        return page(result.map(this::summary));
    }

    @Transactional(readOnly = true)
    public AdminPeopleDtos.UserDetails details(Long userId, int contributionPage, int contributionSize) {
        validatePage(contributionPage, contributionSize);
        if (userId == null || userId < 1) throw new IllegalArgumentException("A valid user ID is required.");
        User user = users.findById(userId).orElseThrow(() -> new NoSuchElementException("User not found."));
        AdminPeopleDtos.AuthorDetails author = null;
        if (user.getRole() == UserRole.AUTHOR) {
            var assignedNovels = novels.findAuthorNovelSummaries(user.getUsername());
            Page<com.seaoftales.content.dto.AuthorChapterContribution> contributions = chapters
                    .findAuthorSubmissionsByCurrentAssignment(user.getUsername(),
                            PageRequest.of(contributionPage, contributionSize));
            author = new AdminPeopleDtos.AuthorDetails(assignedNovels, page(contributions));
        }
        return new AdminPeopleDtos.UserDetails(user.getId(), user.getUsername(), user.getEmail(),
                user.getRole(), user.isEnabled(), user.getPreferredLanguage(), user.getCreatedAt(),
                user.getUpdatedAt(), user.getLastLogin(), author);
    }

    private AdminPeopleDtos.UserSummary summary(User user) {
        return new AdminPeopleDtos.UserSummary(user.getId(), user.getUsername(), user.getEmail(),
                user.getRole(), user.isEnabled(), user.getPreferredLanguage(), user.getCreatedAt(),
                user.getLastLogin());
    }

    private <T> AdminPeopleDtos.PageResponse<T> page(Page<T> result) {
        return new AdminPeopleDtos.PageResponse<>(result.getContent(), result.getNumber(), result.getSize(),
                result.getTotalElements(), result.getTotalPages());
    }

    private void validatePage(int page, int size) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page must be non-negative and size must be between 1 and 100.");
        }
    }
}
