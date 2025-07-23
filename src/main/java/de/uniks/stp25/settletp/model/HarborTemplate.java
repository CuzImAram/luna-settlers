package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.Resources;

public record HarborTemplate(
    int x,
    int y,
    int z,
    Resources type,
    int side
) {

}
