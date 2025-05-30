package de.uniks.stp25.settletp.model;

public record Move  (
        String _id,
        String createdAt,
        String gameId,
        String userId,
        String action,
        int roll,
        Building building
){
}
