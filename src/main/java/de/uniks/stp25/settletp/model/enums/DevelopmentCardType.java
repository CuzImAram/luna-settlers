package de.uniks.stp25.settletp.model.enums;

import com.fasterxml.jackson.annotation.JsonCreator;
import de.uniks.stp25.settletp.controller.ingame.InGameController;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import javafx.scene.image.Image;

public enum DevelopmentCardType {
    NEW("new"),
    VICTORY_POINT("victory-point"),
    MONOPOLY("monopoly"),
    YEAR_OF_PLENTY("year-of-plenty"),
    ROAD_BUILDING("road-building"),
    KNIGHT("knight"),
    UNKNOWN("unknown");

    private final String type;
    private static final Map<String, Image> DEV_CARD_TEXTURES = new HashMap<>();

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

    /**
     * Returns the type of the development card.
     *
     * @return The type of the development card.
     */
    public String getType() {
        return type;
    }

    /**
     * Returns a tooltip description for the development card type.
     *
     * @return A string describing the development card type.
     */
    public String getDescriptionToolTip() {
        return switch (this) {
            case VICTORY_POINT -> "One victory-point, can’t be played out.";
            case MONOPOLY -> "Take one kind of a resource from all players.";
            case YEAR_OF_PLENTY -> "Get two resources of your choice from the bank.";
            case ROAD_BUILDING -> "Place 2 new roads.";
            case KNIGHT -> "Move the robber and steal a resource.";
            default -> "";
        };
    }

    /**
     * Converts a server card type string to the corresponding DevelopmentCardType enum
     */
    public static DevelopmentCardType convertStringToCardType(String cardTypeString) {
        if (cardTypeString == null) {
            return null;
        }

        // Map server card type strings to enum values
        return switch (cardTypeString.toLowerCase()) {
            case "victory-point" -> VICTORY_POINT;
            case "year-of-plenty" -> YEAR_OF_PLENTY;
            case "monopoly" -> MONOPOLY;
            case "road-building" -> ROAD_BUILDING;
            case "knight" -> KNIGHT;
            case "new" -> NEW;
            default -> {
                yield UNKNOWN;
            }
        };
    }

    /**
     * Returns the texture for the given development card type and selection state.
     * If the type is UNKNOWN, it returns a default image.
     *
     * @param type     The development card type.
     * @param selected Whether the card is selected or not.
     * @return The corresponding image for the development card.
     */
    public static Image textureFor(DevelopmentCardType type, boolean selected) {
        String state = selected ? "selected" : "unselected";
        String key;
        if (type == UNKNOWN) {
            key = "getDevCard.png";
        } else {
            key = type.getType() + "_" + state + ".png";
        }

        return DEV_CARD_TEXTURES.computeIfAbsent(key, k -> {
            String path = "/de/uniks/stp25/settletp/assets/devCards/" + k;
            InputStream in = InGameController.class.getResourceAsStream(path);
            return in == null ? null : new Image(in);
        });
    }

    /**
     * Returns the checkbox image for the given enabled state.
     *
     * @param enabled Whether the checkbox is enabled or not.
     * @return The corresponding checkbox image.
     */
    public static Image getCheckboxImage(boolean enabled) {
        String state = enabled ? "selected" : "unselected";
        String key = "checkbox_" + state + ".png";
        return DEV_CARD_TEXTURES.computeIfAbsent(key, k -> {
            String path = "/de/uniks/stp25/settletp/assets/devCards/" + k;
            InputStream in = InGameController.class.getResourceAsStream(path);
            return in == null ? null : new Image(in);
        });
    }
}
