package de.uniks.stp25.settletp.model.dto;


import de.uniks.stp25.settletp.model.DevelopmentCard;
import de.uniks.stp25.settletp.model.enums.*;
import java.util.*;

public record CreateMoveDto(
    String action,
    CreateBuildingDto building,
    RobDto rob,
    Map<Resources, Integer> resources,
    String partner,
    DevelopmentCard developmentCard
) {

}
