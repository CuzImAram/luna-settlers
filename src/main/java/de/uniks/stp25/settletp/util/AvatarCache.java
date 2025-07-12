package de.uniks.stp25.settletp.util;

import java.util.Map;
import de.uniks.stp25.settletp.util.LruCache;
import javafx.scene.image.Image;

public class AvatarCache {

    // LRU – keep at most 128 distinct avatars (size-independent because base64 key is unique)
    private static final Map<String, Image> cache = new LruCache<>(128);

    public static Image get(String base64, double width, double height) {
        if (base64 == null || base64.isBlank()) {
            return AvatarUtil.loadAvatar(null, width, height);
        }

        return cache.computeIfAbsent(base64, b64 -> AvatarUtil.loadAvatar(b64, width, height));
    }
}
