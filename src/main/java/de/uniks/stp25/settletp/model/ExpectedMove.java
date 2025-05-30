package de.uniks.stp25.settletp.model;

import java.util.List;

public record ExpectedMove (
    String action,
    List<Player> players
) {
}
