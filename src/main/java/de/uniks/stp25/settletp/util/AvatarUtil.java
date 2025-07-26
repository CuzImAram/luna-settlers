package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.Constants;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Enumeration;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import javafx.scene.image.Image;
import javax.imageio.ImageIO;

/**
 * Utility class for handling avatar images.
 */
public class AvatarUtil {

    public static final AppLogger log = AppLogger.of(AvatarUtil.class);
    private static final String DATA_URI_PREFIX = "data:image";

    /**
     * Converts an avatar image file to a Base64 encoded string.
     *
     * @param avatarPath the path to the avatar image file
     * @return the Base64 encoded string of the image, or null if an error occurs
     */
    @SuppressWarnings("unused")
    public static String getBase64Avatar(String avatarPath) {
        if (avatarPath == null) {
            return null;
        }
        try {
            File file = new File(avatarPath);
            BufferedImage image = ImageIO.read(file);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(image, "png", baos);
            byte[] bytes = baos.toByteArray();
            return Base64.getEncoder().encodeToString(bytes);
        } catch (IOException e) {
            throw new RuntimeException("Error reading avatar image", e);
        }
    }

    /**
     * Lists resource paths for avatars in the assets folder.
     *
     * @return list of resource paths starting with '/'.
     */
    public static List<String> getAvatarResourcePaths() {
        List<String> list = new ArrayList<>();
        String resourceFolder = "de/uniks/stp25/settletp/assets/avatars";
        ClassLoader cl = AvatarUtil.class.getClassLoader();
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
                throw new RuntimeException("Error while loading avatar icons", e);
            }
        }
        return list;
    }

    /**
     * Encodes a BufferedImage to Base64, scaling it down if necessary so that the encoded string
     * does not exceed maxLength.
     */
    public static String encodeImageWithLimit(BufferedImage image) throws IOException {
        double scale = 1.0;
        while (true) {
            BufferedImage bmp = image;
            if (scale < 0.99) {
                int w = Math.max(1, (int) (image.getWidth() * scale));
                int h = Math.max(1, (int) (image.getHeight() * scale));
                BufferedImage tmp = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
                Graphics2D g2 = tmp.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                    RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(image, 0, 0, w, h, null);
                g2.dispose();
                bmp = tmp;
            }
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            ImageIO.write(bmp, "png", baos);
            byte[] bytes = baos.toByteArray();
            String base64 = Base64.getEncoder().encodeToString(bytes);
            if (base64.length() <= 16384 || scale <= 0.1) {
                return "data:image/png;base64," + base64;
            }
            scale *= 0.8;
        }
    }

    /**
     * Reads an avatar image resource and returns its Base64 encoded string.
     *
     * @param resourcePath the resource path starting with '/'
     * @return Base64 encoded image, or null if error
     */
    public static String getBase64AvatarFromResource(String resourcePath) {
        if (resourcePath == null) {
            return null;
        }
        try (InputStream is = AvatarUtil.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                return null;
            }
            BufferedImage image = ImageIO.read(is);
            if (image == null) {
                return null;
            }
            return encodeImageWithLimit(image);
        } catch (IOException e) {
            throw new RuntimeException("Error encoding avatar immage from path", e);
        }
    }

    public static Image loadAvatar(String src, double width, double height) {
        // Quantise dimensions to avoid thousands of slight variations (e.g. 231px,232px,...)
        int qWidth = quantizeDim(width);
        int qHeight = quantizeDim(height);
        String key = (src == null ? "" : src) + "#" + qWidth + "x" + qHeight;
        try {
            // Re-use already loaded images to avoid flash/flicker when components are re-rendered.
            Image cached = AvatarCacheHolder.CACHE.get(key);
            if (cached != null) {
                return cached;
            }

            Image image;

            // fallback avatar when src is empty
            if (src == null || src.isBlank()) {
                image = new Image(Constants.DEFAULT_AVATAR_BASE64, width, height, true, true);
            } else if (src.startsWith(DATA_URI_PREFIX)) { // Base64-encoded data URI
                int comma = src.indexOf(',');
                if (comma > 0) {
                    String b64 = src.substring(comma + 1);
                    byte[] bytes = Base64.getDecoder().decode(b64.getBytes(StandardCharsets.UTF_8));
                    image = new Image(new ByteArrayInputStream(bytes), width, height, true, true);
                } else {
                    // Malformed data URI – fall back to default
                    image = new Image(Constants.DEFAULT_AVATAR_BASE64, width, height, true, true);
                }
            } else { // File path or URL
                image = new Image(src, width, height, true, true);
                if (image.isError()) {
                    throw new IllegalArgumentException("Image load failed: " + src);
                }
            }

            // store in cache (even fallback), then return – eviction handled by LruCache
            AvatarCacheHolder.CACHE.put(key, image);
            return image;

        } catch (Exception e) {
            log.error("AU", "Failed to load avatar image: " + e.getMessage());
            return new Image(Constants.DEFAULT_AVATAR_BASE64, width, height, true, true);
        }
    }

    public static void clearCache() {
        AvatarCacheHolder.CACHE.clear();
    }

    /**
     * Lazy-initialized holder for the avatar cache to avoid class-loading cycles.
     */
    private static class AvatarCacheHolder {

        // 128 distinct size/variant combinations should be more than enough; older entries are
        // evicted automatically.
        private static final java.util.Map<String, Image> CACHE =
            java.util.Collections.synchronizedMap(new LruCache<>(128));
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
