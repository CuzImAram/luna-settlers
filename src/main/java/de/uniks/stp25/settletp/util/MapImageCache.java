package de.uniks.stp25.settletp.util;

import java.util.Map;
import javafx.scene.image.Image;

public class MapImageCache {

    // LRU – keep at most 64 distinct map templates (fewer than avatars since maps are typically larger)
    private static final Map<String, Image> cache = new LruCache<>(64);

    public static Image get(String base64, double width, double height) {
        if (base64 == null || base64.isBlank()) {
            return MapTemplateUtil.loadMapTemplate(null, width, height);
        }

        return cache.computeIfAbsent(base64, b64 -> MapTemplateUtil.loadMapTemplate(b64, width, height));
    }
}
