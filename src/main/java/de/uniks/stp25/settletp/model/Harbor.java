package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.*;
import java.util.*;

public record Harbor(
    int x,
    int y,
    int z,
    Resources type,
    int side
) {

    public List<HexCorner> getCorners() {
        return List.of(new HexCorner(x, y, z, side, 0), new HexCorner(x, y, z, side, 6));
    }

    public int getTradeRatio() {
        return type == null ? 3 : 2;
    }
}
