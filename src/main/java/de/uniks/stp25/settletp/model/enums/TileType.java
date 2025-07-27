package de.uniks.stp25.settletp.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import com.google.gson.annotations.SerializedName;

public enum TileType {
    @SerializedName("desert")
    DESERT("tile-center-black-hole-square.png"),
    @SerializedName("fields")
    FIELDS("tile-gaia-planet-square.png"),
    @SerializedName("hills")
    HILLS("tile-asteroids-square.png"),
    @SerializedName("mountains")
    MOUNTAINS("tile-moon-square.png"),
    @SerializedName("forest")
    FOREST("tile-carbon-nebula-square.png"),
    @SerializedName("pasture")
    PASTURE("tile-space-whales-square.png"),
    @SerializedName("backup")
    SPACER(null),
    @SerializedName("random")
    RANDOM("tile-spacer.png");


    private final String assetFileName;

    TileType(String assetFileName) {
        this.assetFileName = assetFileName;
    }

    /**
     * @return the associated tile image filename under assets/map/tiles
     */
    public String getAssetFileName() {
        return assetFileName;
    }

    // jackson output
    @JsonValue
    public String toJson() {
        return name().toLowerCase();
    }

    // find the correct enum
    @JsonCreator
    public static TileType fromJson(String value) {
        return TileType.valueOf(value.toUpperCase());
    }

}
