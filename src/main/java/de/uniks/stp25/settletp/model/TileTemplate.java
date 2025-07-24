package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.enums.TileType;

public record TileTemplate(
    int x,
    int y,
    int z,
    TileType type,
    String numberToken
) {
}
