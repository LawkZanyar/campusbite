package com.campusbite.menuadmin;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.campusbite.common.BusinessException;

/**
 * M4 Menu & Stock Management (owner: Pasha).
 * Saves an uploaded menu photo safely:
 *  - only JPEG or PNG, at most 2 MB,
 *  - a NEW random file name (UUID) - never the name the user's computer sent,
 *  - in a folder outside the source code (campusbite.upload-dir, default "uploads").
 * The photo is then served at /images/&lt;file&gt; by ImageWebConfig.
 */
@Component
public class ImageStorage {

    /** Largest photo we accept: 2 MB in bytes. */
    public static final long MAX_BYTES = 2 * 1024 * 1024;

    private final Path folder;

    /** @param uploadDir the folder from application.properties (campusbite.upload-dir) */
    public ImageStorage(@Value("${campusbite.upload-dir:uploads}") String uploadDir) {
        this.folder = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    /**
     * Stores the photo and returns its web address, e.g. "/images/3f2a...e1.png".
     * Returns null when no file was chosen (the item keeps its old photo).
     *
     * @throws BusinessException for a wrong type, a too big file, or a disk problem
     */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        String extension = extensionFor(file.getContentType());
        if (extension == null) {
            throw new BusinessException("Please upload a JPEG or PNG image.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new BusinessException("The image can be at most 2 MB.");
        }
        String fileName = UUID.randomUUID() + extension;
        try (InputStream in = file.getInputStream()) {
            Files.createDirectories(folder);
            Files.copy(in, folder.resolve(fileName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BusinessException("The image could not be saved. Please try again.");
        }
        return "/images/" + fileName;
    }

    /** The folder the photos are saved in (used by ImageWebConfig). */
    public Path getFolder() {
        return folder;
    }

    /** Helper: ".jpg" / ".png" for the allowed content types, null for anything else. */
    private String extensionFor(String contentType) {
        if ("image/jpeg".equals(contentType)) {
            return ".jpg";
        }
        if ("image/png".equals(contentType)) {
            return ".png";
        }
        return null;
    }
}
