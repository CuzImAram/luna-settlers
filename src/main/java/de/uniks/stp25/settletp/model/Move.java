package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.dto.*;
import de.uniks.stp25.settletp.model.enums.*;
import java.util.Map;

public record Move(
    String _id,
    String createdAt,
    String gameId,
    String userId,
    String action,
    int roll,
    String building,
    RobDto rob,
    Map<Resources, Integer> resources,
    String partner,
    String developmentCard
) {

}
