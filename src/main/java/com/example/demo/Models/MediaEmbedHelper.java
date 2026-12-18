package com.example.demo.Models;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Detecta el tipo de enlace musical de una publicación (vacío, YouTube, SoundCloud,
 * Spotify o archivo de audio directo) y construye la URL oficial del reproductor embebido.
 */
public final class MediaEmbedHelper {

    public static final String NONE = "NONE";
    public static final String YOUTUBE = "YOUTUBE";
    public static final String SOUNDCLOUD = "SOUNDCLOUD";
    public static final String SPOTIFY = "SPOTIFY";
    public static final String AUDIO = "AUDIO";

    private static final Pattern YT_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{6,20}$");
    private static final Pattern SPOTIFY_PATH_PATTERN = Pattern.compile(
            "/(?:intl-[a-zA-Z-]+/)?(?:embed/)?(track|album|playlist|episode|show|artist)/([a-zA-Z0-9]+)"
    );

    private MediaEmbedHelper() {
    }

    public record ResolvedMedia(String kind, String embedUrl, String originalUrl) {
        public boolean hasMedia() {
            return !NONE.equals(kind) && embedUrl != null && !embedUrl.isBlank();
        }
    }

    public static ResolvedMedia resolve(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return new ResolvedMedia(NONE, null, null);
        }
        String trimmed = rawUrl.trim();
        if (trimmed.startsWith("/")) {
            return new ResolvedMedia(AUDIO, trimmed, trimmed);
        }

        try {
            URI uri = URI.create(trimmed);
            String host = uri.getHost() == null ? "" : uri.getHost().toLowerCase(Locale.ROOT);
            String path = uri.getRawPath() == null ? "" : uri.getRawPath();

            // 1. YouTube (youtube.com/watch?v=..., youtu.be/..., youtube.com/shorts/..., music.youtube.com)
            if (host.equals("youtu.be") || host.endsWith(".youtu.be")
                    || host.equals("youtube.com") || host.endsWith(".youtube.com")
                    || host.equals("youtube-nocookie.com") || host.endsWith(".youtube-nocookie.com")) {
                String videoId = extractYoutubeVideoId(host, path, uri.getRawQuery());
                if (videoId != null) {
                    return new ResolvedMedia(YOUTUBE, "https://www.youtube.com/embed/" + videoId + "?rel=0", trimmed);
                }
            }

            // 2. SoundCloud (soundcloud.com/artista/tema, sets, w.soundcloud.com/player)
            if (host.equals("soundcloud.com") || host.endsWith(".soundcloud.com")) {
                if (host.startsWith("w.soundcloud.com") && path.startsWith("/player")) {
                    return new ResolvedMedia(SOUNDCLOUD, trimmed, trimmed);
                }
                String cleanScUrl = (host.equals("on.soundcloud.com"))
                        ? trimmed
                        : ("https://soundcloud.com" + path);
                String encoded = URLEncoder.encode(cleanScUrl, StandardCharsets.UTF_8);
                String widgetUrl = "https://w.soundcloud.com/player/?url=" + encoded
                        + "&color=%23d4af37&auto_play=false&hide_related=true&show_comments=false&show_user=true&show_reposts=false&show_teaser=false";
                return new ResolvedMedia(SOUNDCLOUD, widgetUrl, trimmed);
            }

            // 3. Spotify (open.spotify.com/track/..., /intl-es/track/..., album, playlist)
            if (host.equals("spotify.com") || host.endsWith(".spotify.com")) {
                Matcher m = SPOTIFY_PATH_PATTERN.matcher(path);
                if (m.find()) {
                    String type = m.group(1).toLowerCase(Locale.ROOT);
                    String id = m.group(2);
                    String embed = "https://open.spotify.com/embed/" + type + "/" + id + "?utm_source=generator&theme=0";
                    return new ResolvedMedia(SPOTIFY, embed, trimmed);
                }
            }
        } catch (RuntimeException ignored) {
            // Si no se puede parsear como URI especial, cae a reproductor de audio estándar
        }

        return new ResolvedMedia(AUDIO, trimmed, trimmed);
    }

    private static String extractYoutubeVideoId(String host, String path, String query) {
        String candidate = null;
        if (host.contains("youtu.be")) {
            String cleanPath = path.startsWith("/") ? path.substring(1) : path;
            int slash = cleanPath.indexOf('/');
            candidate = slash >= 0 ? cleanPath.substring(0, slash) : cleanPath;
        } else {
            if (path.startsWith("/watch") && query != null) {
                for (String param : query.split("&")) {
                    int eq = param.indexOf('=');
                    String k = eq >= 0 ? param.substring(0, eq) : param;
                    String v = eq >= 0 ? param.substring(eq + 1) : "";
                    if ("v".equals(k) && !v.isBlank()) {
                        candidate = v;
                        break;
                    }
                }
            } else {
                for (String prefix : new String[]{"/shorts/", "/embed/", "/live/", "/v/"}) {
                    if (path.startsWith(prefix)) {
                        String rest = path.substring(prefix.length());
                        int slash = rest.indexOf('/');
                        candidate = slash >= 0 ? rest.substring(0, slash) : rest;
                        break;
                    }
                }
            }
        }
        if (candidate != null && YT_ID_PATTERN.matcher(candidate).matches()) {
            return candidate;
        }
        return null;
    }
}
