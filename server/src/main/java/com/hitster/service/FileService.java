package com.hitster.service;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Base64;

/**
 * Utility service for handling local file system operations.
 * Profile pictures enter and leave the API as Base64 image data URLs, while the
 * server persists the decoded bytes as files named by user ID.
 */
public class FileService {

    private static final Path UPLOAD_DIR = Paths.get("server", "uploads", "profile_pictures");
    private static final int MAX_PROFILE_IMAGE_BYTES = 5 * 1024 * 1024;

    /**
     * Saves a Base64 image data URL as the user's profile picture.
     *
     * @param imageDataUrl Base64 image data URL received from the client
     * @param userId user ID used as the persisted file name
     * @return internal relative path to the saved file
     * @throws IOException If the target directory cannot be created or written
     * @throws IllegalArgumentException If the image data URL is invalid
     */
    public static String saveProfilePicture(String imageDataUrl, long userId) throws IOException {
        ImageData imageData = decodeImageDataUrl(imageDataUrl);
        Path absoluteUploadDir = UPLOAD_DIR.toAbsolutePath().normalize();
        Files.createDirectories(absoluteUploadDir);

        String fileName = userId + extensionForMimeType(imageData.mimeType());
        Path targetFilePath = absoluteUploadDir.resolve(fileName).normalize();
        if (!targetFilePath.startsWith(absoluteUploadDir)) {
            throw new IOException("Invalid profile picture target path.");
        }

        Path tempFilePath = absoluteUploadDir.resolve("." + userId + ".tmp").normalize();
        Files.write(tempFilePath, imageData.bytes(), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        deleteExistingProfilePictures(userId, absoluteUploadDir);
        Files.move(tempFilePath, targetFilePath, StandardCopyOption.REPLACE_EXISTING);
        return UPLOAD_DIR.resolve(fileName).toString();
    }

    /**
     * Validates optional image content without saving it.
     */
    public static void validateProfilePictureDataUrl(String imageDataUrl) {
        if (imageDataUrl == null || imageDataUrl.trim().isEmpty()) {
            return;
        }

        decodeImageDataUrl(imageDataUrl);
    }

    /**
     * Reads a saved profile picture and returns it as a Base64 image data URL.
     */
    public static String readProfilePictureAsDataUrl(String storedPicturePath) {
        if (storedPicturePath == null || storedPicturePath.trim().isEmpty()) {
            return null;
        }

        if (storedPicturePath.trim().startsWith("data:image/")) {
            return storedPicturePath.trim();
        }

        try {
            Path imagePath = resolveStoredPicturePath(storedPicturePath);
            if (imagePath == null || !Files.exists(imagePath)) {
                return null;
            }

            byte[] imageBytes = Files.readAllBytes(imagePath);
            if (imageBytes.length == 0) {
                return null;
            }

            String mimeType = Files.probeContentType(imagePath);
            if (mimeType == null || !mimeType.startsWith("image/")) {
                mimeType = mimeTypeForExtension(imagePath);
            }

            return "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(imageBytes);
        } catch (IOException | IllegalArgumentException e) {
            e.printStackTrace();
            return null;
        }
    }

    private static ImageData decodeImageDataUrl(String imageDataUrl) {
        if (imageDataUrl == null || imageDataUrl.trim().isEmpty()) {
            throw new IllegalArgumentException("Profile picture content is empty.");
        }

        String value = imageDataUrl.trim();
        if (!value.startsWith("data:image/")) {
            throw new IllegalArgumentException("Profile picture must be a Base64 image data URL.");
        }

        int commaIndex = value.indexOf(',');
        if (commaIndex <= 0) {
            throw new IllegalArgumentException("Profile picture is not a valid Base64 image.");
        }

        String metadata = value.substring(0, commaIndex).toLowerCase();
        String base64Part = value.substring(commaIndex + 1).trim();

        if (!metadata.contains(";base64")) {
            throw new IllegalArgumentException("Profile picture must be Base64-encoded.");
        }

        if (base64Part.isEmpty()) {
            throw new IllegalArgumentException("Profile picture Base64 content is empty.");
        }

        byte[] decoded;
        try {
            decoded = Base64.getDecoder().decode(base64Part);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Profile picture is not a valid Base64 image.", e);
        }

        if (decoded.length == 0) {
            throw new IllegalArgumentException("Profile picture is empty.");
        }

        if (decoded.length > MAX_PROFILE_IMAGE_BYTES) {
            throw new IllegalArgumentException("Profile picture exceeds size limit.");
        }

        String mimeType = metadata.substring("data:".length(), metadata.indexOf(';'));
        if (!isAllowedMimeType(mimeType)) {
            throw new IllegalArgumentException("Profile picture must be PNG, JPG, JPEG, or GIF.");
        }

        return new ImageData(decoded, mimeType);
    }

    private static void deleteExistingProfilePictures(long userId, Path absoluteUploadDir) throws IOException {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(absoluteUploadDir, userId + ".*")) {
            for (Path path : stream) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static Path resolveStoredPicturePath(String storedPicturePath) {
        Path path = Paths.get(storedPicturePath.trim());
        if (path.isAbsolute()) {
            return path.normalize();
        }

        Path currentDirectoryPath = Paths.get("").toAbsolutePath().resolve(path).normalize();
        if (Files.exists(currentDirectoryPath)) {
            return currentDirectoryPath;
        }

        return Paths.get("").toAbsolutePath().resolve("..").resolve(path).normalize();
    }

    private static String extensionForMimeType(String mimeType) {
        return switch (mimeType) {
            case "image/jpeg", "image/jpg" -> ".jpg";
            case "image/gif" -> ".gif";
            default -> ".png";
        };
    }

    private static boolean isAllowedMimeType(String mimeType) {
        return "image/png".equals(mimeType)
                || "image/jpeg".equals(mimeType)
                || "image/jpg".equals(mimeType)
                || "image/gif".equals(mimeType);
    }

    private static String mimeTypeForExtension(Path imagePath) {
        String fileName = imagePath.getFileName().toString().toLowerCase();
        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            return "image/jpeg";
        }
        if (fileName.endsWith(".gif")) {
            return "image/gif";
        }
        return "image/png";
    }

    private record ImageData(byte[] bytes, String mimeType) {
    }
}
