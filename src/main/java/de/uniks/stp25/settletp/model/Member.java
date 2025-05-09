package de.uniks.stp25.settletp.model;

public record Member(
    String createdAt,
    String updatedAt,
    String gameId,
    String userId,
    boolean ready
) {

}
