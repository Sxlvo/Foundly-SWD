package model.utils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ImageContentTypesTest {

    @Test
    void testNormalizeOrNull_AllowedAndDisallowedTypes() {
        assertEquals("image/png", ImageContentTypes.normalizeOrNull("image/png"));
        assertEquals("image/jpeg", ImageContentTypes.normalizeOrNull("IMAGE/JPEG; charset=utf-8"));
        assertEquals("image/jpeg", ImageContentTypes.normalizeOrNull(" image/jpg "));
        assertEquals("image/webp", ImageContentTypes.normalizeOrNull("image/webp"));
        assertEquals("image/gif", ImageContentTypes.normalizeOrNull("image/gif"));

        assertNull(ImageContentTypes.normalizeOrNull(null));
        assertNull(ImageContentTypes.normalizeOrNull(""));
        assertNull(ImageContentTypes.normalizeOrNull("   "));
        assertNull(ImageContentTypes.normalizeOrNull("text/html"));
        assertNull(ImageContentTypes.normalizeOrNull("image/svg+xml"));
    }

    @Test
    void testNormalizeOrDefault() {
        assertEquals("image/png", ImageContentTypes.normalizeOrDefault("image/png", "image/jpeg"));
        assertEquals("image/jpeg", ImageContentTypes.normalizeOrDefault("text/html", "image/jpeg"));
        assertEquals("image/png", ImageContentTypes.normalizeOrDefault(null, "image/png"));
    }
}
