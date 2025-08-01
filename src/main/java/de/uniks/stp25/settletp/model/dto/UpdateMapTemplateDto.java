package de.uniks.stp25.settletp.model.dto;

import de.uniks.stp25.settletp.model.HarborTemplate;
import de.uniks.stp25.settletp.model.TileTemplate;
import java.util.List;

public record UpdateMapTemplateDto(
    String name,
    String icon,
    String description,
    List<TileTemplate> tiles,
    List<HarborTemplate> harbors
) {

}
