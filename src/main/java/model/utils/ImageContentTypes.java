package model.utils;

import java.util.Locale;
import java.util.Set;

public final class ImageContentTypes {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp",
            "image/gif"
    );

    private ImageContentTypes() {
    }

    public static String normalizeOrDefault(String contentType, String fallback) {
        String normalized = normalizeOrNull(contentType);
        return normalized != null ? normalized : fallback;
    }

    public static String normalizeOrNull(String contentType) {
        if (contentType == null) {
            return null;
        }
        int semicolon = contentType.indexOf(';');
        String mediaType = (semicolon >= 0 ? contentType.substring(0, semicolon) : contentType)
                .trim()
                .toLowerCase(Locale.ROOT);
        if ("image/jpg".equals(mediaType)) {
            mediaType = "image/jpeg";
        }
        return ALLOWED_TYPES.contains(mediaType) ? mediaType : null;
    }
}
