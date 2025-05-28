package de.uniks.stp25.settletp.util;

import javafx.scene.image.Image;

import java.util.HashMap;
import java.util.Map;

public class AvatarCache {
    private static final Map<String, Image> cache = new HashMap<>();

    public static Image get(String base64, double width, double height) {
        if (base64 == null || base64.isBlank()) {
            return AvatarUtil.loadAvatar(null, width, height);
        }

        return cache.computeIfAbsent(base64, b64 -> AvatarUtil.loadAvatar(b64, width, height));
    }
}