package de.uniks.stp25.settletp.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

import com.google.gson.annotations.SerializedName;

public enum TileType {
    @SerializedName("desert")
    DESERT,
    @SerializedName("fields")
    FIELDS,
    @SerializedName("hills")
    HILLS,
    @SerializedName("mountains")
    MOUNTAINS,
    @SerializedName("forest")
    FOREST,
    @SerializedName("pasture")
    PASTURE;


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
