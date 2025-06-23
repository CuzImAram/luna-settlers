package de.uniks.stp25.settletp.model;

import java.util.List;

public record Map(
    String gameId,
    List<Tile> tiles,
    List<Harbor> harbors
) {

}
