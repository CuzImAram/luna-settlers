package de.uniks.stp25.settletp.model.dto;

public record CreateMemberDto(
    boolean ready,
    String color,
    String password,
    Boolean spectator
) {

}
