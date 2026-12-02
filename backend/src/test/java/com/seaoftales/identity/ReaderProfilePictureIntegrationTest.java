package com.seaoftales.identity;

import com.seaoftales.content.enums.Language;
import com.seaoftales.identity.entity.User;
import com.seaoftales.identity.enums.UserRole;
import com.seaoftales.identity.repository.UserRepository;
import com.seaoftales.storage.ImageStorageService;
import com.seaoftales.storage.ImageUploadPolicy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ReaderProfilePictureIntegrationTest {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @MockitoSpyBean private ImageStorageService storage;

    private User reader;

    @BeforeEach
    void setUp() {
        reader = saveUser("picture_reader_" + suffix(), UserRole.READER, "old-picture.png");
    }

    @Test
    void authenticatedReaderCanReplaceOwnPictureAndProfileApiReturnsUpdatedUrl() throws Exception {
        doReturn("replacement.png").when(storage).store(any(), eq(ImageUploadPolicy.PROFILE_PICTURE));

        mvc.perform(updateRequest(reader.getUsername(), new MockMultipartFile(
                        "profilePicture", "untrusted.txt", "text/plain", new byte[]{1, 2, 3})))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(reader.getUsername()))
                .andExpect(jsonPath("$.profilePicture").value("/api/profiles/" + reader.getUsername() + "/picture"));

        org.assertj.core.api.Assertions.assertThat(users.findById(reader.getId()).orElseThrow().getProfilePicture())
                .isEqualTo("replacement.png");
        verify(storage).delete("old-picture.png");
        mvc.perform(get("/api/profiles/{username}", reader.getUsername()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profilePicture").value("/api/profiles/" + reader.getUsername() + "/picture"));
    }

    @Test
    void unauthenticatedRequestIsRejected() throws Exception {
        mvc.perform(multipart("/api/profiles/me").with(csrf())
                        .file(imageFile())
                        .with(request -> { request.setMethod("PATCH"); return request; }))
                .andExpect(status().isForbidden());
        verifyNoInteractions(storage);
    }

    @Test
    void requestCannotChangeAnotherReadersPicture() throws Exception {
        User other = saveUser("picture_other_" + suffix(), UserRole.READER, "other-picture.png");
        doReturn("replacement.png").when(storage).store(any(), eq(ImageUploadPolicy.PROFILE_PICTURE));

        mvc.perform(multipart("/api/profiles/me").with(csrf())
                        .file(imageFile())
                        .param("username", other.getUsername())
                        .with(user(reader.getUsername()).roles("READER"))
                        .with(request -> { request.setMethod("PATCH"); return request; }))
                .andExpect(status().isOk());

        org.assertj.core.api.Assertions.assertThat(users.findById(reader.getId()).orElseThrow().getProfilePicture())
                .isEqualTo("replacement.png");
        org.assertj.core.api.Assertions.assertThat(users.findById(other.getId()).orElseThrow().getProfilePicture())
                .isEqualTo("other-picture.png");
    }

    @Test
    void nonReaderCannotUpdateProfilePicture() throws Exception {
        User author = saveUser("picture_author_" + suffix(), UserRole.AUTHOR, "author-picture.png");
        doReturn("replacement.png").when(storage).store(any(), eq(ImageUploadPolicy.PROFILE_PICTURE));

        mvc.perform(updateRequest(author.getUsername(), imageFile()))
                .andExpect(status().isForbidden());

        org.assertj.core.api.Assertions.assertThat(users.findById(author.getId()).orElseThrow().getProfilePicture())
                .isEqualTo("author-picture.png");
        verify(storage).delete("replacement.png");
    }

    @Test
    void emptyUploadIsRejected() throws Exception {
        mvc.perform(updateRequest(reader.getUsername(), new MockMultipartFile("profilePicture", "empty.png", "image/png", new byte[0])))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Choose a non-empty profile picture."));
        verifyNoInteractions(storage);
        assertExistingPicture();
    }

    @Test
    void oversizedUploadIsRejectedBeforeStorage() throws Exception {
        mvc.perform(updateRequest(reader.getUsername(), new MockMultipartFile("profilePicture", "large.png", "image/png", new byte[1_048_577])))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.message").value("Profile pictures must be 1 MB or smaller."));
        verifyNoInteractions(storage);
        assertExistingPicture();
    }

    @Test
    void invalidImageContentIsRejectedAndExistingPictureIsKept() throws Exception {
        mvc.perform(updateRequest(reader.getUsername(), new MockMultipartFile(
                        "profilePicture", "fake.png", "image/png", "not an image".getBytes())))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Choose a valid JPEG, PNG, or GIF image. Animated GIFs are not supported."));
        assertExistingPicture();
    }

    @Test
    void truncatedPngIsRejectedAsInvalidInputAndLeavesExistingPictureUnchanged() throws Exception {
        byte[] validPng = pngBytes();
        byte[] truncated = java.util.Arrays.copyOf(validPng, 24);

        mvc.perform(updateRequest(reader.getUsername(), new MockMultipartFile(
                        "profilePicture", "truncated.png", "image/png", truncated)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Choose a valid JPEG, PNG, or GIF image. Animated GIFs are not supported."));

        assertExistingPicture();
    }

    @Test
    void storageFailureDoesNotReplaceExistingPicture() throws Exception {
        doThrow(new IOException("disk unavailable")).when(storage).store(any(), eq(ImageUploadPolicy.PROFILE_PICTURE));

        mvc.perform(updateRequest(reader.getUsername(), imageFile()))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Profile picture could not be saved. Please try again."));
        assertExistingPicture();
    }

    private void assertExistingPicture() {
        org.assertj.core.api.Assertions.assertThat(users.findById(reader.getId()).orElseThrow().getProfilePicture())
                .isEqualTo("old-picture.png");
    }

    private org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder updateRequest(
            String username, MockMultipartFile file) {
        return multipart("/api/profiles/me").file(file)
                .with(csrf())
                .with(user(username).roles("READER"))
                .with(request -> { request.setMethod("PATCH"); return request; });
    }

    private MockMultipartFile imageFile() {
        return new MockMultipartFile("profilePicture", "picture.png", "image/png", new byte[]{1});
    }

    private byte[] pngBytes() throws IOException {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(10, 10, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.io.ByteArrayOutputStream output = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image, "png", output);
        return output.toByteArray();
    }

    private User saveUser(String username, UserRole role, String picture) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPasswordHash("test-hash");
        user.setRole(role);
        user.setPreferredLanguage(Language.ENGLISH);
        user.setProfilePicture(picture);
        return users.saveAndFlush(user);
    }

    private String suffix() { return UUID.randomUUID().toString().replace("-", "").substring(0, 12); }
}
