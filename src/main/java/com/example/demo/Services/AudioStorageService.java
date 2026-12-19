package com.example.demo.Services;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AudioStorageService {

    public static final String URL_PREFIX = "/audio/uploads/";
    private static final long MAX_BYTES = 20L * 1024 * 1024; // 20 MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("mp3", "wav", "ogg", "m4a");
    private static final Map<String, MediaType> CONTENT_TYPES = Map.of(
            "mp3", MediaType.parseMediaType("audio/mpeg"),
            "wav", MediaType.parseMediaType("audio/wav"),
            "ogg", MediaType.parseMediaType("audio/ogg"),
            "m4a", MediaType.parseMediaType("audio/mp4")
    );

    private final Path storageDir = Paths.get("data", "audio").toAbsolutePath().normalize();

    public AudioStorageService() {
        try {
            Files.createDirectories(storageDir);
        } catch (IOException ignored) {
        }
    }

    public String storeAudio(String prefix, Long entityId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Seleccioná un archivo de audio válido.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("El archivo de audio no puede superar los 20 MB.");
        }

        String ext = extractExtension(file.getOriginalFilename(), file.getContentType());
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new IllegalArgumentException("Formato de audio no soportado. Usá MP3, WAV, OGG o M4A.");
        }

        String safePrefix = (prefix == null ? "track" : prefix.replaceAll("[^a-zA-Z0-9_-]", ""));
        String filename = "track-" + safePrefix + "-" + (entityId != null ? entityId : 0) + "-"
                + UUID.randomUUID().toString().substring(0, 8) + "." + ext;

        try {
            Files.createDirectories(storageDir);
            Path target = storageDir.resolve(filename).normalize();
            if (!target.startsWith(storageDir)) {
                throw new IllegalArgumentException("Nombre de archivo de audio inválido.");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return URL_PREFIX + filename;
        } catch (IOException e) {
            throw new IllegalStateException("No se pudo guardar el archivo de audio.");
        }
    }

    public static boolean isValidInternalAudioUrl(String url) {
        if (url == null || !url.startsWith(URL_PREFIX) || url.contains("..")) {
            return false;
        }
        String filename = url.substring(URL_PREFIX.length());
        return !filename.isBlank() && filename.length() <= 160 && filename.matches("[a-zA-Z0-9._-]+");
    }

    public Path resolveStoredAudio(String filename) {
        if (filename == null || filename.isBlank() || !filename.matches("[a-zA-Z0-9._-]+") || filename.contains("..")) {
            return null;
        }
        Path candidate = storageDir.resolve(filename).normalize();
        if (!candidate.startsWith(storageDir) || !Files.isRegularFile(candidate)) {
            return null;
        }
        return candidate;
    }

    public MediaType mediaTypeFor(String filename) {
        if (filename == null) return MediaType.APPLICATION_OCTET_STREAM;
        int dot = filename.lastIndexOf('.');
        String ext = dot >= 0 ? filename.substring(dot + 1).toLowerCase(Locale.ROOT) : "";
        return CONTENT_TYPES.getOrDefault(ext, MediaType.APPLICATION_OCTET_STREAM);
    }

    private String extractExtension(String originalFilename, String contentType) {
        if (originalFilename != null && originalFilename.contains(".")) {
            String ext = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT).trim();
            if (ALLOWED_EXTENSIONS.contains(ext)) {
                return ext;
            }
        }
        if (contentType != null) {
            String ct = contentType.toLowerCase(Locale.ROOT);
            if (ct.contains("mpeg") || ct.contains("mp3")) return "mp3";
            if (ct.contains("wav") || ct.contains("wave")) return "wav";
            if (ct.contains("ogg")) return "ogg";
            if (ct.contains("mp4") || ct.contains("m4a") || ct.contains("aac")) return "m4a";
        }
        return "";
    }
}
