package de.uniks.stp25.settletp.util;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Objects;
import javafx.scene.image.Image;
import javax.imageio.ImageIO;

/**
 * Utility class for handling map template images.
 */
public class MapTemplateUtil {

    public static final AppLogger log = AppLogger.of(MapTemplateUtil.class);
    private static final String DATA_URI_PREFIX = "data:image";

    // Default map template fallback image
    private static final Image FALLBACK_IMAGE = new Image(Objects.requireNonNull(
        MapTemplateUtil.class.getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/icons/undefined-map-icon.png")));

    /**
     * Converts a map template image file to a Base64 encoded string.
     *
     * @param templatePath the path to the map template image file
     * @return the Base64 encoded string of the image, or null if an error occurs
     */
    @SuppressWarnings("unused")
    public static String getBase64MapTemplate(String templatePath) {
        if (templatePath == null) {
            return null;
        }
        try {
            File file = new File(templatePath);
            BufferedImage image = ImageIO.read(file);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            byte[] bytes = baos.toByteArray();
            return Base64.getEncoder().encodeToString(bytes);
        } catch (IOException e) {
            throw new RuntimeException("Error reading map template image", e);
        }
    }

    public static Image loadMapTemplate(String src, double width, double height) {
        // Quantise dimensions to avoid thousands of slight variations (e.g. 231px,232px,...)
        int qWidth = quantizeDim(width);
        int qHeight = quantizeDim(height);
        String key = (src == null ? "" : src) + "#" + qWidth + "x" + qHeight;
        try {
            // Re-use already loaded images to avoid flash/flicker when components are re-rendered.
            Image cached = MapTemplateCacheHolder.CACHE.get(key);
            if (cached != null) {
                return cached;
            }

            Image image;

            // fallback map template when src is empty
            if (src == null || src.isBlank()) {
                // Try to load default from Constants, fall back to fallback image if not available
                image = getDefaultMapTemplateImage(width, height);
            } else if (src.startsWith(DATA_URI_PREFIX)) { // Base64-encoded data URI
                int comma = src.indexOf(',');
                if (comma > 0) {
                    String b64 = src.substring(comma + 1);
                    byte[] bytes = Base64.getDecoder().decode(b64.getBytes(StandardCharsets.UTF_8));
                    image = new Image(new ByteArrayInputStream(bytes), width, height, true, true);
                } else {
                    // Malformed data URI – fall back to default
                    image = getDefaultMapTemplateImage(width, height);
                }
            } else if (src.startsWith("http://") || src.startsWith("https://")) {
                // Don't load from internet URLs for performance reasons - use fallback instead
                image = getDefaultMapTemplateImage(width, height);
            } else { // Local file path or resource
                image = new Image(src, width, height, true, true);
                if (image.isError()) {
                    throw new IllegalArgumentException("Map template image load failed: " + src);
                }
            }

            // store in cache (even fallback), then return – eviction handled by LruCache
            MapTemplateCacheHolder.CACHE.put(key, image);
            return image;

        } catch (Exception e) {
            log.error("MTU", "Failed to load map template image: " + e.getMessage());
            return getDefaultMapTemplateImage(width, height);
        }
    }

    private static Image getDefaultMapTemplateImage(double width, double height) {
        // Use quantized dimensions to ensure consistency with caching
        int qWidth = quantizeDim(width);
        int qHeight = quantizeDim(height);

        // For fallback image, we need to create a scaled version if dimensions are specified
        if (qWidth > 0 && qHeight > 0) {
            // Load the fallback image with quantized dimensions for consistency
            return new Image(Objects.requireNonNull(
                MapTemplateUtil.class.getResourceAsStream(
                    "/de/uniks/stp25/settletp/assets/icons/undefined-map-icon.png")),
                qWidth, qHeight, true, true);
        } else {
            return FALLBACK_IMAGE;
        }
    }

    public static void clearCache() {
        MapTemplateCacheHolder.CACHE.clear();
    }

    /**
     * Lazy-initialized holder for the map template cache to avoid class-loading cycles.
     */
    private static class MapTemplateCacheHolder {

        // 64 distinct size/variant combinations should be enough for map templates; older entries are
        // evicted automatically.
        private static final java.util.Map<String, Image> CACHE =
            java.util.Collections.synchronizedMap(new LruCache<>(64));
    }

    private static int quantizeDim(double d) {
        if (d <= 32) {
            return 32;
        } else if (d <= 64) {
            return 64;
        } else if (d <= 128) {
            return 128;
        } else if (d <= 256) {
            return 256;
        } else {
            return 512;
        }
    }
}
