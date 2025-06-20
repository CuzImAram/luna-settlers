package de.uniks.stp25.settletp.model.dto;

public record UpdateGameDto(
    String name,
    String owner,
    String password,
    boolean started
) {

}
