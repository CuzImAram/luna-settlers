package de.uniks.stp25.settletp.util;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.awt.Color;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for image encoding with size limit in AvatarUtil.
 */
public class AvatarUtilEncodeTest {

    @Test
    public void testEncodeImageWithLimitFromFile() throws Exception {
        // Create a large test image (e.g., 200x200)
        BufferedImage img = new BufferedImage(200, 200, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 200; x++) {
            for (int y = 0; y < 200; y++) {
                img.setRGB(x, y, Color.RED.getRGB());
            }
        }
        // Use reflection to invoke private method
        var method = AvatarUtil.class.getDeclaredMethod(
            "encodeImageWithLimit", BufferedImage.class, int.class);
        method.setAccessible(true);
        String dataUri = (String) method.invoke(null, img, 16384);
        assertNotNull(dataUri, "Encoded data URI should not be null");
        assertTrue(dataUri.startsWith("data:image/png;base64,"),
            "Data URI must have correct prefix");
        assertTrue(dataUri.length() <= 16384,
            () -> "Encoded data URI length must not exceed limit: " + dataUri.length());
    }
}