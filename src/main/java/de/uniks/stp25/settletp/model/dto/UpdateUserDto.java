package de.uniks.stp25.settletp.model.dto;

import java.util.List;

public record UpdateUserDto(
    String name,
    String status,
    String avatar,
    List<String> friends,
    String password
) {

}
