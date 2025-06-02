package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.TileType;

public record Tile (
        int x,
        int y,
        int z,
        TileType type,
        int numberToken
) {
}
