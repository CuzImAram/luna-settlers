package de.uniks.stp25.settletp.model;

public record Message(
    String createdAt,
    String updatedAt,
    String _id,
    String sender,
    String body
) {

}
