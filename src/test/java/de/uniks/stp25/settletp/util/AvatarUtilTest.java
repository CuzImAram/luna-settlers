package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for AvatarUtil methods.
 */
public class AvatarUtilTest {

    @Test
    public void testGetAvatarResourcePaths() {
        List<String> paths = AvatarUtil.getAvatarResourcePaths();
        // Expect default avatars to be present
        assertTrue(paths.contains("/de/uniks/stp25/settletp/assets/avatars/default_avatar.png"),
            "default_avatar.png should be listed");
        assertTrue(paths.contains("/de/uniks/stp25/settletp/assets/avatars/default_avatar.png"),
            "default_avatar.png should be listed");
        // Paths should start with '/'
        for (String path : paths) {
            assertTrue(path.startsWith("/"), () -> "Resource path must start with '/': " + path);
            assertTrue(path.contains("assets/avatars/"),
                () -> "Resource path must contain avatars folder: " + path);
        }
    }

    @Test
    public void testGetBase64AvatarFromResource() {
        List<String> paths = AvatarUtil.getAvatarResourcePaths();
        for (String path : paths) {
            String dataUri = AvatarUtil.getBase64AvatarFromResource(path);
            assertNotNull(dataUri, () -> "Data URI should not be null for path: " + path);
            // Should be a Data URI with base64 prefix
            assertTrue(dataUri.startsWith("data:image/"),
                () -> "Data URI should start with 'data:image/': " + dataUri);
            assertTrue(dataUri.contains(";base64,"),
                () -> "Data URI should contain ';base64,': " + dataUri);
            // Should not exceed max length
            assertTrue(dataUri.length() <= 16384,
                () -> String.format("Data URI too long (%d chars): %s", dataUri.length(), path));
        }
        // Null input should return null
        assertNull(AvatarUtil.getBase64AvatarFromResource(null));
        // Nonexistent resource should return null
        assertNull(AvatarUtil.getBase64AvatarFromResource("/no/such/file.png"));
    }
}