package de.uniks.stp25.settletp.model;

import org.jetbrains.annotations.NotNull;

import java.util.List;

public record MapTemplate(
    String createdAt,
    String updatedAt,
    String _id,
    String name,
    String icon,
    String description,
    String createdBy,
    int votes,
    List<TileTemplate> tiles,
    List<HarborTemplate> harbors
) {

}
