package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.enums.BuildingType;
import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import javafx.scene.image.Image;

/**
 * Utility that lazily loads and caches the player figure textures (outpost/starbase) used to
 * represent settlements and cities on the board.
 */
final class FigureTextures {

    private static final String BASE_PATH = "/de/uniks/stp25/settletp/assets/map/figures/";

    private static final Map<BuildingType, Image> CACHE = new EnumMap<>(BuildingType.class);

    private FigureTextures() {
    }

    static Image forType(BuildingType type) {
        // only settlement and city have textures; others return null
        return CACHE.computeIfAbsent(type, FigureTextures::loadImage);
    }

    private static Image loadImage(BuildingType type) {
        String filename = switch (type) {
            case SETTLEMENT -> "structure-outpost.png";
            case CITY -> "structure-starbase.png";
            default -> null;
        };
        if (filename == null) {
            return null;
        }
        return new Image(
            Objects.requireNonNull(FigureTextures.class.getResourceAsStream(BASE_PATH + filename)));
    }
}
