package de.uniks.stp25.settletp.model.dto;


public record UpdateUserDto(
    String name,
    String status,
    String avatar,
    String password
) {

}
