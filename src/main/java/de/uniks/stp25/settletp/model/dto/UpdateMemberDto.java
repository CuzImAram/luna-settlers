package de.uniks.stp25.settletp.model.dto;

public record UpdateMemberDto(
    boolean ready,
    String color,
    Boolean spectator
) {

}
