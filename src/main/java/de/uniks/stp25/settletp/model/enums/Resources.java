package de.uniks.stp25.settletp.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.google.gson.annotations.SerializedName;
import java.io.InputStream;
import javafx.scene.image.Image;
import com.fasterxml.jackson.annotation.*;
import com.google.gson.annotations.*;
import de.uniks.stp25.settletp.controller.ingame.*;
import java.io.*;
import java.util.EnumMap;
import javafx.scene.image.*;
import java.io.InputStream;
import java.util.Collections;
import java.util.Map;
import java.util.stream.Collectors;
import javafx.scene.image.Image;

/**
 * Enumeration of all available resource types in the game.
 * <p>
 * The values are exposed in JSON using their lower-case representation (e.g. "grain"). Jackson as
 * well as Gson can therefore (de)serialize the enum in a case-insensitive way. This behaviour is
 * aligned with the existing {@link TileType} and {@link BuildingEnum} implementations.
 */
public enum Resources {

    @SerializedName("grain")
    GRAIN("food"),
    @SerializedName("brick")
    BRICK("alloys"),
    @SerializedName("ore")
    ORE("helium"),
    @SerializedName("lumber")
    LUMBER("carbonfiber"),
    @SerializedName("wool")
    WOOL("biofiber"),

    // keep last so regular resources are preferred during valueOf look-ups
    UNKNOWN("");

    private final String assetFileName;

    Resources(String assetFileName) {
        this.assetFileName = assetFileName;
    }

    /**
     * @return the associated tile image filename under assets/map/tiles
     */
    public String getAssetFileName() {
        return "resource-" + assetFileName + ".png";
    }

    /**
     * Serialise the enum as a lower-case string so that the produced JSON matches the format
     * expected by the backend (e.g. "grain").
     */
    @Override
    public String toString() {
        return name().toLowerCase();
    }

    /**
     * Deserialise a resource type from JSON in a case-insensitive manner. If the value does not
     * match any known resource, {@link #UNKNOWN} is returned instead of causing a mapping
     * exception.
     */
    @JsonCreator
    public static Resources fromJson(String value) {
        if (value == null) {
            return UNKNOWN;
        }
        try {
            return Resources.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return UNKNOWN;
        }
    }

    private static final java.util.Map<Resources, Image> RESOURCE_TEXTURES =
        new java.util.EnumMap<>(Resources.class);

    public static Image textureFor(Resources type) {
        return RESOURCE_TEXTURES.computeIfAbsent(type, t -> {
            String path = "/de/uniks/stp25/settletp/assets/hud/" + t.getAssetFileName();
            InputStream in = Resources.class.getResourceAsStream(path);
            if (in == null) {
                return null;
            }
            return new Image(in);
        });
    }

    public static Image getHarborTexture(Resources resources) {
        String path =
            "/de/uniks/stp25/settletp/assets/map/harbors/trading_station_" + (resources != null
                ? resources.name().toLowerCase() : "general") + ".png";
        InputStream in = InGameController.class.getResourceAsStream(path);
        if (in == null) {
            return null;
        }
        return new Image(in);
    }

    public static Map<Resources, Integer> invert(Map<Resources, Integer> resources) {
        if (resources == null) {
            return Collections.emptyMap();
        }
        Map<Resources, Integer> invertedMap = new EnumMap<>(Resources.class);
        for (Map.Entry<Resources, Integer> entry : resources.entrySet()) {
            if (entry.getValue() != null) {
                invertedMap.put(entry.getKey(), -entry.getValue());
            }
        }
        return invertedMap;
    }
}
