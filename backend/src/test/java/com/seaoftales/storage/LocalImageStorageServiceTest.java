package com.seaoftales.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class LocalImageStorageServiceTest {
    @TempDir Path directory;

    private MockMultipartFile png(int width, int height) throws Exception {
        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return new MockMultipartFile("profilePicture", "picture.png", "image/png", output.toByteArray());
    }

    @Test
    void acceptsValidProfilePictureAndDeletesGeneratedReference() throws Exception {
        LocalImageStorageService storage = new LocalImageStorageService(directory.toString());
        String reference = storage.store(png(100, 100), ImageUploadPolicy.PROFILE_PICTURE);
        assertTrue(Files.isRegularFile(directory.resolve(reference)));
        storage.delete(reference);
        assertFalse(Files.exists(directory.resolve(reference)));
    }

    @Test
    void rejectsProfilePictureAboveCompressedLimitBeforeDecoding() {
        LocalImageStorageService storage = new LocalImageStorageService(directory.toString());
        byte[] oversized = new byte[1_048_577];
        assertThrows(IllegalArgumentException.class, () -> storage.store(new MockMultipartFile("file", "x.png", "image/png", oversized), ImageUploadPolicy.PROFILE_PICTURE));
    }

    @Test
    void rejectsEmptyAndUnsupportedProfilePictureContent() {
        LocalImageStorageService storage = new LocalImageStorageService(directory.toString());
        assertThrows(IllegalArgumentException.class, () -> storage.store(
                new MockMultipartFile("profilePicture", "empty.png", "image/png", new byte[0]),
                ImageUploadPolicy.PROFILE_PICTURE));
        assertThrows(IllegalArgumentException.class, () -> storage.store(
                new MockMultipartFile("profilePicture", "fake.png", "image/png", "not an image".getBytes()),
                ImageUploadPolicy.PROFILE_PICTURE));
        assertDirectoryEmpty();
    }

    @Test
    void rejectsTruncatedPngAsInvalidContentWithoutWritingAFile() throws Exception {
        LocalImageStorageService storage = new LocalImageStorageService(directory.toString());
        byte[] valid = png(100, 100).getBytes();
        byte[] truncated = Arrays.copyOf(valid, 24);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class, () -> storage.store(
                new MockMultipartFile("profilePicture", "truncated.png", "image/png", truncated),
                ImageUploadPolicy.PROFILE_PICTURE));

        assertEquals("Only valid image files are supported.", error.getMessage());
        assertTrue(error.getCause() instanceof java.io.IOException);
        assertDirectoryEmpty();
    }

    @Test
    void continuesAcceptingSupportedStaticJpegPngAndGifProfilePictures() throws Exception {
        LocalImageStorageService storage = new LocalImageStorageService(directory.toString());
        BufferedImage image = new BufferedImage(100, 100, BufferedImage.TYPE_INT_RGB);

        for (String format : new String[]{"jpeg", "png", "gif"}) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            assertTrue(ImageIO.write(image, format, output));
            String filename = "picture." + (format.equals("jpeg") ? "jpg" : format);
            String reference = storage.store(new MockMultipartFile(
                    "profilePicture", filename, "application/octet-stream", output.toByteArray()),
                    ImageUploadPolicy.PROFILE_PICTURE);
            assertTrue(Files.isRegularFile(directory.resolve(reference)), format);
        }
    }

    private void assertDirectoryEmpty() {
        try (Stream<Path> entries = Files.list(directory)) {
            assertEquals(0, entries.count());
        } catch (java.io.IOException exception) {
            fail("Could not inspect temporary upload directory", exception);
        }
    }

    @Test
    void rejectsProfilePictureDimensionsAndPixelCount() throws Exception {
        LocalImageStorageService storage = new LocalImageStorageService(directory.toString());
        assertThrows(IllegalArgumentException.class, () -> storage.store(png(1_025, 1), ImageUploadPolicy.PROFILE_PICTURE));
        assertThrows(IllegalArgumentException.class, () -> storage.store(png(1, 1_025), ImageUploadPolicy.PROFILE_PICTURE));
        assertThrows(IllegalArgumentException.class, () -> storage.store(png(1_001, 1_000), ImageUploadPolicy.PROFILE_PICTURE));
    }

    @Test
    void coverPolicyDoesNotApplyProfileDimensions() throws Exception {
        LocalImageStorageService storage = new LocalImageStorageService(directory.toString());
        String reference = storage.store(png(1_500, 1_500), ImageUploadPolicy.NOVEL_COVER);
        assertTrue(Files.isRegularFile(directory.resolve(reference)));
    }
}
