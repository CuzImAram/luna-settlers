package de.uniks.stp25.settletp.model.enums;

import com.fasterxml.jackson.annotation.*;
import com.google.gson.annotations.*;
import de.uniks.stp25.settletp.controller.ingame.*;
import java.io.*;
import javafx.scene.image.*;

/**
 * Enumeration of all available resource types in the game.
 * <p>
 * The values are exposed in JSON using their lower-case representation (e.g. "grain"). Jackson as
 * well as Gson can therefore (de)serialize the enum in a case-insensitive way. This behaviour is
 * aligned with the existing {@link TileType} and {@link BuildingEnum} implementations.
 */
public enum Resources {

    @SerializedName("grain")
    GRAIN,
    @SerializedName("brick")
    BRICK,
    @SerializedName("ore")
    ORE,
    @SerializedName("lumber")
    LUMBER,
    @SerializedName("wool")
    WOOL,

    // keep last so regular resources are preferred during valueOf look-ups
    UNKOWN;

    /**
     * Serialise the enum as a lower-case string so that the produced JSON matches the format
     * expected by the backend (e.g. "grain").
     */
    @JsonValue
    public String toJson() {
        return name().toLowerCase();
    }

    /**
     * Deserialise a resource type from JSON in a case-insensitive manner. If the value does not
     * match any known resource, {@link #UNKOWN} is returned instead of causing a mapping
     * exception.
     */
    @JsonCreator
    public static Resources fromJson(String value) {
        if (value == null) {
            return UNKOWN;
        }
        try {
            return Resources.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return UNKOWN;
        }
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
}
