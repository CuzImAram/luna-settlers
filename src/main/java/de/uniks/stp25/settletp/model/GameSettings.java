package de.uniks.stp25.settletp.model;

public record GameSettings(
    int mapRadius,
    int victoryPoints,
    String mapTemplate,
    boolean roll7,
    int startingResources
) {

}
