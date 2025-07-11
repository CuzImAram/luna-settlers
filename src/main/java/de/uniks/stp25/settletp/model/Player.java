package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import java.util.List;
import java.util.Map;

public record Player(
    String gameId,
    String userId,
    String color,
    boolean active,
    int foundingRoll,
    Map<Resources, Integer> resources,
    Map<BuildingEnum, Integer> remainingBuildings,
    int victoryPoints,
    int longestRoad,
    Map<Resources, Integer> previousTradeOffer,
    List<DevelopmentCard> developmentCards,
    int tradeStatus
) {

}
