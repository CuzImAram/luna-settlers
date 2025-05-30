package de.uniks.stp25.settletp.model.dto;

import de.uniks.stp25.settletp.model.enums.BuildingEnum;

import java.util.List;

public record CreateBuildingDto(
        double x,
        double y,
        double z,
        List<Integer> side,
        BuildingEnum type
){
}
