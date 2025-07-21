package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.*;
import java.awt.image.*;
import java.io.*;
import java.net.*;
import java.nio.charset.*;
import java.util.*;
import java.util.List;
import java.util.jar.*;
import javafx.scene.image.Image;
import javax.imageio.*;

/**
 * Utility class for handling map template images.
 */
public class MapTemplateUtil {
    public static final AppLogger log = AppLogger.of(MapTemplateUtil.class);
    private static final String DATA_URI_PREFIX = "data:image";

    // Default map template fallback image
    private static final Image FALLBACK_IMAGE = new Image(Objects.requireNonNull(
        MapTemplateUtil.class.getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/icons/map_fallback.png")));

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

    /**
     * Lists resource paths for map templates in the assets folder.
     *
     * @return list of resource paths starting with '/'.
     */
    public static List<String> getMapTemplateResourcePaths() {
        List<String> list = new ArrayList<>();
        String resourceFolder = "de/uniks/stp25/settletp/assets/maptemplates";
        ClassLoader cl = MapTemplateUtil.class.getClassLoader();
        URL url = cl.getResource(resourceFolder);
        if (url != null) {
            try {
                URI uri = url.toURI();
                if ("file".equals(uri.getScheme())) {
                    File folder = new File(uri);
                    File[] files = folder.listFiles();
                    if (files != null) {
                        for (File file : files) {
                            String name = file.getName().toLowerCase();
                            if ((name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(
                                ".jpeg")) && file.isFile()) {
                                list.add("/" + resourceFolder + "/" + file.getName());
                            }
                        }
                    }
                } else if ("jar".equals(uri.getScheme())) {
                    String path = uri.getSchemeSpecificPart();
                    String[] parts = path.split("!");
                    String jarPath = parts[0].replaceFirst("file:", "");
                    try (JarFile jar = new JarFile(
                        URLDecoder.decode(jarPath, StandardCharsets.UTF_8))) {
                        Enumeration<JarEntry> entries = jar.entries();
                        while (entries.hasMoreElements()) {
                            JarEntry entry = entries.nextElement();
                            String name = entry.getName();
                            if (name.startsWith(resourceFolder + "/") && !entry.isDirectory()) {
                                list.add("/" + name);
                            }
                        }
                    }
                }
            } catch (URISyntaxException | IOException e) {
                throw new RuntimeException("Error while loading map template icons", e);
            }
        }
        return list;
    }

    /**
     * Reads a map template image resource and returns its Base64 encoded string.
     *
     * @param resourcePath the resource path starting with '/'
     * @return Base64 encoded image, or null if error
     */
    public static String getBase64MapTemplateFromResource(String resourcePath) {
        if (resourcePath == null) {
            return null;
        }
        try (InputStream is = MapTemplateUtil.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                return null;
            }
            BufferedImage image = ImageIO.read(is);
            if (image == null) {
                return null;
            }
            return AvatarUtil.encodeImageWithLimit(image);
        } catch (IOException e) {
            throw new RuntimeException("Error encoding map template image from path", e);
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
        try {
            // Try to get from Constants if available, otherwise use fallback image
            if (Constants.DEFAULT_MAP_TEMPLATE_BASE64 != null) {
                return new Image(Constants.DEFAULT_MAP_TEMPLATE_BASE64, width, height, true, true);
            }
        } catch (Exception e) {
            // If Constants is not available or causes issues, use fallback image
        }

        // For fallback image, we need to create a scaled version if dimensions are specified
        if (width > 0 && height > 0) {
            // Load the fallback image again with specific dimensions
            return new Image(Objects.requireNonNull(
                MapTemplateUtil.class.getResourceAsStream(
                    "/de/uniks/stp25/settletp/assets/icons/map_fallback.png")),
                width, height, true, true);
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
