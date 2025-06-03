package de.uniks.stp25.settletp.model.dto;

import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;

import java.util.List;

public record CreateBuildingDto(
        double x,
        double y,
        double z,
        int side,
        BuildingEnum type
){
}
