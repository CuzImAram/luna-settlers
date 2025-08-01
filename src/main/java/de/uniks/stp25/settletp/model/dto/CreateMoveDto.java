package de.uniks.stp25.settletp.model.dto;


import de.uniks.stp25.settletp.model.enums.Resources;
import java.util.Map;

public record CreateMoveDto(
    String action,
    CreateBuildingDto building,
    RobDto rob,
    Map<Resources, Integer> resources,
    String partner,
    String developmentCard
) {

}
