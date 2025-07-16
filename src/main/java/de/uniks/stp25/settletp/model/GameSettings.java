package de.uniks.stp25.settletp.model;

public record GameSettings(
    int mapRadius,
    int victoryPoints,
    boolean roll7,
    int startingResources
) {

}
