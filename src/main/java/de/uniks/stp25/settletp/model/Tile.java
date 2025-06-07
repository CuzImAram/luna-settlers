package de.uniks.stp25.settletp.model;

import de.uniks.stp25.settletp.model.enums.TileType;

/**
 * Immutable record describing a tile in axial cube coordinates plus logical type and number token.
 *
 * A tile object is typically deserialized from the REST API where the JSON representation already
 * contains a valid {@code type} field (e.g. "forest", "hills", ...). Therefore no defensive
 * defaulting is required here; the constructor keeps the value as-is so that potential
 * data-mismatches can be detected early instead of being silently hidden.
 */
public record Tile(
        int x,
        int y,
        int z,
        TileType type,
        int numberToken
) {
}
