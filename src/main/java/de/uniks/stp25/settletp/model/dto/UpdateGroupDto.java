package de.uniks.stp25.settletp.model.dto;

import java.util.List;

public record UpdateGroupDto(
    String name,
    List<String> members
) {

}
