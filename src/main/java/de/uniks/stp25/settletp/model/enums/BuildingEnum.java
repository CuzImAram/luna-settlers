package de.uniks.stp25.settletp.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;

public enum BuildingEnum {
    ROAD,
    SETTLEMENT,
    CITY;

    // jackson output
    @JsonValue
    public String toJson() {
        return name().toLowerCase();
    }

    // find the correct enum
    @JsonCreator
    public static BuildingEnum fromJson(String value) {
        return BuildingEnum.valueOf(value.toUpperCase());
    }
}
