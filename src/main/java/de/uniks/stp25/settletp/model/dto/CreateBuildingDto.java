package de.uniks.stp25.settletp.model.dto;

import de.uniks.stp25.settletp.model.enums.BuildingEnum;

public record CreateBuildingDto(
    double x,
    double y,
    double z,
    int side,
    BuildingEnum type
) {

}
