package de.uniks.stp25.settletp.model.dto;

import de.uniks.stp25.settletp.model.HarborTemplate;
import de.uniks.stp25.settletp.model.TileTemplate;

public record UpdateMapTemplateDto(
    String name,
    String icon,
    String description,
    TileTemplate tiles,
    HarborTemplate harbors
) {

}
