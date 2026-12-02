package com.seaoftales.identity.service;

import com.seaoftales.identity.dto.PublicProfileResponse;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.identity.repository.PendingRegistrationRepository;
import com.seaoftales.identity.entity.User;
import org.springframework.stereotype.Service;
import org.springframework.core.io.Resource;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.access.AccessDeniedException;
import com.seaoftales.identity.enums.UserRole;

@Service
public class PublicProfileService {
    private final UserRepository users;
    private final PendingRegistrationRepository pendingRegistrations;

    public PublicProfileService(UserRepository users, PendingRegistrationRepository pendingRegistrations) {
        this.users = users;
        this.pendingRegistrations = pendingRegistrations;
    }

    public PublicProfileResponse getProfile(String username) {
        User user = requirePublicProfileOwner(username);
        return new PublicProfileResponse(user.getUsername(), user.getRole().name(),
                user.getProfilePicture() == null ? null : "/api/profiles/" + user.getUsername() + "/picture");
    }

    public User requirePublicProfileOwner(String username) {
        if (username == null || username.isBlank()) throw new IllegalArgumentException("Profile not found.");
        return users.findByUsername(username.trim())
                .filter(user -> user.getRole() != com.seaoftales.identity.enums.UserRole.AUTHOR)
                .orElseThrow(() -> new IllegalArgumentException("Profile not found."));
    }

    public Resource getPicture(String username, com.seaoftales.storage.ImageStorageService storage) {
        var user = users.findByUsername(username == null ? "" : username.trim()).orElseThrow(() -> new IllegalArgumentException("Profile not found."));
        return storage.load(user.getProfilePicture());
    }

    @Transactional
    public String updateReaderPicture(String username, String imageReference) {
        var user = users.findByUsernameForUpdate(username)
                .orElseThrow(() -> new IllegalArgumentException("Profile not found."));
        if (user.getRole() != UserRole.READER) {
            throw new AccessDeniedException("Only Readers can update their profile picture.");
        }
        String previousReference = user.getProfilePicture();
        user.setProfilePicture(imageReference);
        users.saveAndFlush(user);
        return previousReference;
    }

    public boolean isPictureReferenced(String imageReference) {
        return users.existsByProfilePicture(imageReference)
                || pendingRegistrations.existsByProfilePictureAndConsumedFalse(imageReference);
    }
}
