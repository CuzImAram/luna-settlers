package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.util.*;
import java.util.*;
import javafx.scene.image.*;
import javafx.scene.paint.*;

/**
 * Utility that lazily loads and caches the player figure textures (outpost/starbase) used to
 * represent settlements and cities on the board.
 */
public final class FigureTextures {

    private static final String BASE_PATH = "/de/uniks/stp25/settletp/assets/map/figures/";

    private static final Map<BuildingType, Map<Color, Image>> CACHE = new EnumMap<>(
        BuildingType.class);

    private FigureTextures() {
    }

    static Image forType(BuildingType type, Color color) {
        // only settlement and city have textures; others return null
        return CACHE.computeIfAbsent(type, t -> new HashMap<>())
            .computeIfAbsent(color, c -> loadImage(type, c));
    }

    private static Image loadImage(BuildingType type, Color color) {
        String filename = switch (type) {
            case SETTLEMENT -> "structure-outpost.png";
            case CITY -> "structure-starbase.png";
            default -> null;
        };
        if (filename == null) {
            return null;
        }
        return ControllerUtil.tintImage(new Image(
                Objects.requireNonNull(FigureTextures.class.getResourceAsStream(BASE_PATH + filename))),
            color);
    }

    public static void clear() {
        CACHE.forEach((key, value) -> value.clear());
        CACHE.clear();
    }
}
