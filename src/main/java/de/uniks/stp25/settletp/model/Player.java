package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;

import java.util.List;
import java.util.Map;

public record Player (
        String gameId,
        String userId,
        String color,
        int foundingRoll,
        List<Map<Resources, Integer>> resources,
        List<Map<BuildingEnum, Integer>> remainingBuildings
) {
}
