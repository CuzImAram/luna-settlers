package de.uniks.stp25.settletp.model;

public record Vote(
    String createdAt,
    String updatedAt,
    String mapId,
    String userId,
    int score
) {

}
