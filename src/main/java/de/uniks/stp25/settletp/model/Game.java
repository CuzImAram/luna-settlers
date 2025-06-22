package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.*;
import java.util.Map;

public record Game(
    String createdAt,
    String updatedAt,
    String _id,
    String name,
    String owner,
    int members,
    boolean started,
    Map<GameSettings, Integer> settings
) {

}
