package de.uniks.stp25.settletp.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum DevelopmentCardType {
    KNIGHT("knight"),
    ROAD_BUILDING("roadBuilding"),
    YEAR_OF_PLENTY("yearOfPlenty"),
    MONOPOLY("monopoly"),
    VICTORY_POINT("victoryPoint"),
    UNKNOWN("unknown");

    private final String type;

    DevelopmentCardType(String type) {
        this.type = type;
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
     * Deserialise a development card type from JSON in a case-insensitive manner. If the value does not
     * match any known resource, {@link #UNKNOWN} is returned instead of causing a mapping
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

    public String getType() {
        return type;
    }
}
