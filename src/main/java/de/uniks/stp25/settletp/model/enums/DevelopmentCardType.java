package de.uniks.stp25.settletp.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.google.gson.annotations.SerializedName;
import java.util.EnumMap;
import java.util.Map;

public enum DevelopmentCardType {
    NEW("new"),
    VICTORY_POINT("victoryPoint"),
    @SerializedName("knight")
    KNIGHT("alien"),
    ROAD_BUILDING("roadBuilding"),
    YEAR_OF_PLENTY("yearOfPlenty"),
    MONOPOLY("monopoly"),
    UNKNOWN("unknown");

    private final String type;

    DevelopmentCardType(String type) {
        this.type = type;
    }

    /**
     * Deserialise a development card type from JSON in a case-insensitive manner. If the value does
     * not match any known resource, {@link #UNKNOWN} is returned instead of causing a mapping
     * exception.
     */
    @JsonCreator
    public static DevelopmentCardType fromJson(String value) {
        if (value == null) {
            return UNKNOWN;
        }
        try {
            return DevelopmentCardType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return UNKNOWN;
        }
    }

    /**
     * Serialise the enum as a lower-case string so that the produced JSON matches the format
     * expected by the backend (e.g. "roadBuilding").
     */
    @Override
    public String toString() {
        return name().toLowerCase();
    }

    /**
     * Returns a cost map for the development card type. This map contains 1 Food, 1 Biofiber, and 1
     * Helium resources.
     */
    public static Map<Resources, Integer> getCostCard() {
        Map<Resources, Integer> costMap = new EnumMap<>(Resources.class);
        costMap.put(Resources.GRAIN, 1);
        costMap.put(Resources.WOOL, 1);
        costMap.put(Resources.ORE, 1);
        return costMap;
    }

    public String getType() {
        return type;
    }
}
