package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.BuildingEnum;

import java.util.List;

public record Building (
        int x,
        int y,
        int z,
        String _id,
        List<Integer> side,
        BuildingEnum type,
        String gameId,
        String owner

) {
}
