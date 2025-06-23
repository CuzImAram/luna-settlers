package de.uniks.stp25.settletp.model.dto;

import de.uniks.stp25.settletp.model.*;

public record UpdateGameDto(
    String name,
    String owner,
    String password,
    boolean started,
    GameSettings settings
) {

}
