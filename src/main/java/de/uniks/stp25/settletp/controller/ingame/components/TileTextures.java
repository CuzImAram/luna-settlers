package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.enums.TileType;
import javafx.scene.image.Image;
import javafx.scene.paint.ImagePattern;
import javafx.scene.paint.Paint;

import java.util.EnumMap;
import java.util.Map;

/**
 * Utility class that lazily loads and caches {@link ImagePattern}s for each {@link TileType}.
 * <p>
 * The {@code ImagePattern}s are used to texture the hexagon tiles on the board instead of the
 * previous plain colour fill.
 */
public final class TileTextures {

    /**
     * path inside the resources folder where the tile textures are located
     */
    private static final String BASE_PATH = "/de/uniks/stp25/settletp/assets/map/tiles/";

    /**
     * Singleton cache
     */
    private static final Map<TileType, Paint> CACHE = new EnumMap<>(TileType.class);

    private TileTextures() {
        // util class
    }

    /**
     * Obtain the {@link Paint} (actually an {@link ImagePattern}) that should be used for the given tile type.
     * The pattern is loaded only once and cached for subsequent requests to avoid unnecessary IO.
     *
     * @param type the logical tile type
     * @return the paint that textures the tile
     */
    /**
     * Obtain the Paint for the given tile type, without scaling (cached singleton).
     */
    static Paint forType(TileType type) {
        return CACHE.computeIfAbsent(type, TileTextures::loadPattern);
    }

    /**
     * Obtain the Paint for the given tile type at specific dimensions. This variant does not cache
     * the result, since dimensions may vary dynamically.
     *
     * @param type   the logical tile type
     * @param width  the desired pattern width in user coordinates
     * @param height the desired pattern height in user coordinates
     * @return the paint that textures the tile at the given size
     */
    public static Paint forType(TileType type, double width, double height) {
        String path = BASE_PATH + type.getAssetFileName();
        Image img = new Image(TileTextures.class.getResourceAsStream(path), 0, 0, true, true);

        if (img.isError()) {
            return javafx.scene.paint.Color.GRAY;
        }

        double imgW = img.getWidth();
        double imgH = img.getHeight();

        if (imgW <= 0 || imgH <= 0) {
            return new ImagePattern(img, 0, 0, 1, 1, true);
        }

        // Calculate scaling factor to fit the image within the shape
        double scale = Math.min(width / imgW, height / imgH);

        // Scaled dimensions
        double scaledW = imgW * scale;
        double scaledH = imgH * scale;

        // Offset to center the image
        double offsetX = (width - scaledW) / 2;
        double offsetY = (height - scaledH) / 2;

        // Use the ImagePattern with absolute pixel dimensions
        return new ImagePattern(img, offsetX, offsetY, scaledW, scaledH, false);
    }


    private static Paint loadPattern(TileType type) {
        String path = BASE_PATH + type.getAssetFileName();
        Image img = new Image(TileTextures.class.getResourceAsStream(path));
        if (img.isError()) {
            return javafx.scene.paint.Color.GRAY;
        }
        return new ImagePattern(img, 0, 0, 1, 1, true);
    }
}
