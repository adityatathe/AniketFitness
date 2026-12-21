package com.aniket.aniketfitness.util;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import org.springframework.web.multipart.MultipartFile;

/**
 * Validates uploaded files (size, MIME type, and magic-byte signatures)
 * and ensures resolved storage paths remain strictly within the upload root.
 */
public final class FileSecurityUtil {

    public static final long MAX_UPLOAD_BYTES = 10L * 1024L * 1024L;

    private static final Set<String> ALLOWED_IMAGE_MIME = Set.of(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
        "image/gif"
    );

    private static final Set<String> ALLOWED_REPORT_MIME = Set.of(
        "application/pdf",
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp"
    );

    private FileSecurityUtil() {}

    public static String validateUpload(MultipartFile file, boolean allowPdf) throws IOException {
        if (file == null || file.isEmpty()) {
            return "Please choose a valid file.";
        }
        if (file.getSize() > MAX_UPLOAD_BYTES) {
            return "File exceeds the 10 MB limit.";
        }
        String mime = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ENGLISH).trim();
        Set<String> allowed = allowPdf ? ALLOWED_REPORT_MIME : ALLOWED_IMAGE_MIME;
        if (!allowed.contains(mime)) {
            return allowPdf
                ? "Only PDF, JPEG, PNG, or WebP files are allowed."
                : "Only JPEG, PNG, WebP, or GIF images are allowed.";
        }
        byte[] bytes = file.getBytes();
        if (!matchesMagicBytes(bytes, mime, allowPdf)) {
            return "Uploaded file content does not match its declared file type.";
        }
        return null;
    }

    public static Path resolveContainedPath(Path root, Path target) {
        Path normalizedRoot = root.toAbsolutePath().normalize();
        Path normalizedTarget = target.toAbsolutePath().normalize();
        if (!normalizedTarget.startsWith(normalizedRoot)) {
            throw new SecurityException("Invalid file path outside upload root");
        }
        return normalizedTarget;
    }

    private static boolean matchesMagicBytes(byte[] bytes, String mime, boolean allowPdf) {
        if (bytes == null || bytes.length < 4) return false;
        if (allowPdf && "application/pdf".equals(mime)) {
            return bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F';
        }
        if ("image/png".equals(mime)) {
            return bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G';
        }
        if ("image/jpeg".equals(mime) || "image/jpg".equals(mime)) {
            return (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
        }
        if ("image/gif".equals(mime)) {
            return bytes[0] == 'G' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == '8';
        }
        if ("image/webp".equals(mime)) {
            return bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
        }
        return false;
    }
}
