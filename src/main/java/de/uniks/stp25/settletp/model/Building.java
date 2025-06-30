package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.BuildingEnum;

public record Building(
    int x,
    int y,
    int z,
    String _id,
    int side,
    BuildingEnum type,
    String gameId,
    String owner

) {

    public HexCorner toIdentifiableHexCorner() {
        int x = this.x();
        int y = this.y();
        int z = this.z();
        int side = this.side();
        switch (side) {
            case 2 -> {
                side = 6;
                x = this.x + 1;
                z = this.z - 1;
            }
            case 4 -> {
                side = 0;
                y = this.y - 1;
                z = this.z + 1;
            }
            case 8 -> {
                side = 0;
                x = this.x - 1;
                z = this.z + 1;
            }
            case 10 -> {
                side = 6;
                y = this.y + 1;
                z = this.z - 1;
            }
        }
        return new HexCorner(x, y, z, side);
    }
}
