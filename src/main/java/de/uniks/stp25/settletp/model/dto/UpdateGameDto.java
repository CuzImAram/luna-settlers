package de.uniks.stp25.settletp.model.dto;

import de.uniks.stp25.settletp.model.enums.*;
import java.util.*;

public record UpdateGameDto(
    String name,
    String owner,
    String password,
    boolean started,
    Map<GameSettings, Integer> settings
) {

}
