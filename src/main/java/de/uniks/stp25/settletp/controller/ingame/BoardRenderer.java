package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import de.uniks.stp25.settletp.controller.ingame.components.SettlementComponent;
import de.uniks.stp25.settletp.controller.ingame.components.CityComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.TileType;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Provider;
// Removed resize listeners; debouncing moved to controller
import javafx.scene.layout.Pane;

/**
 * Utility class that encapsulates the board rendering logic:
 * computing layout, creating and placing tile and element components.
 */
public final class BoardRenderer {

    private BoardRenderer() {
        // util class
    }

    /**
     * Render the entire board into the given pane, populating tiles, settlements, cities, and roads.
     */

    /**
     * Renders the given list of tiles onto the supplied {@link Pane}. The caller is responsible
     * for providing a complete list of tiles (e.g. acquired through the REST service). No fallback
     * to locally generated demo data is performed anymore – this method always relies on the
     * supplied tiles.
     */
    public static void renderBoard(Pane boardPane,
                                   List<Tile> tiles,
                                   Provider<HexTileComponent> tileProvider,
                                   Provider<SettlementComponent> settlementProvider,
                                   Provider<CityComponent> cityProvider,
                                   Provider<RoadComponent> roadProvider) {
        boardPane.getChildren().clear();

        if (tiles == null || tiles.isEmpty()) {
            // Nothing to render (yet).
            return;
        }

        int radius = 2;
        int cols = radius * 2 + 1;
        int rows = cols;

        double maxHexSizeByWidth = boardPane.getWidth() / (Math.sqrt(3) * (cols - 0.5));
        double maxHexSizeByHeight = boardPane.getHeight() / (2 + 1.5 * (rows - 1));

        double hexSize = Math.min(maxHexSizeByWidth, maxHexSizeByHeight) * 0.9;
        if (hexSize < 5) hexSize = 5;
        double hexWidth = Math.sqrt(3) * hexSize;

        class RenderInfo {
            final Tile tile;
            final double cx, cy;
            RenderInfo(Tile t, double x, double y) { tile = t; cx = x; cy = y; }
        }

        List<RenderInfo> renderInfos = new ArrayList<>();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;

        for (Tile tile : tiles) {
            int q = tile.x();
            int r = tile.z();
            double cx = hexWidth * (q + r / 2.0);
            double cy = (3.0 / 2.0) * hexSize * r;
            renderInfos.add(new RenderInfo(tile, cx, cy));
            if (cx < minX) minX = cx;
            if (cy < minY) minY = cy;
            if (cx > maxX) maxX = cx;
            if (cy > maxY) maxY = cy;
        }

        double boardPixelWidth = (maxX - minX) + hexWidth;
        double boardPixelHeight = (maxY - minY) + hexSize * 2;

        double offsetX = (boardPane.getWidth() - boardPixelWidth) / 2 - minX + hexWidth / 2;
        double offsetY = (boardPane.getHeight() - boardPixelHeight) / 2 - minY + hexSize;

        // Create and place tile components
        for (RenderInfo info : renderInfos) {
            HexTileComponent comp = tileProvider.get();
            comp.setTile(info.tile);
            comp.setHexSize(hexSize);
            comp.render();
            comp.setLayoutX(info.cx + offsetX - hexSize);
            comp.setLayoutY(info.cy + offsetY - hexSize);
            boardPane.getChildren().add(comp);
        }

        // Demo: settlement at vertex 0 of center tile
        double centralCx = offsetX;
        double centralCy = offsetY;

        SettlementComponent settlement = settlementProvider.get();
        settlement.setBaseSize(hexSize * 0.3);
        settlement.render();
        double angle0 = Math.toRadians(-30);
        settlement.setLayoutX(centralCx + hexSize * Math.cos(angle0));
        settlement.setLayoutY(centralCy + hexSize * Math.sin(angle0));
        boardPane.getChildren().add(settlement);

        CityComponent city = cityProvider.get();
        city.setBaseSize(hexSize * 0.35);
        city.render();
        double angle2 = Math.toRadians(90);
        city.setLayoutX(centralCx + hexSize * Math.cos(angle2));
        city.setLayoutY(centralCy + hexSize * Math.sin(angle2));
        boardPane.getChildren().add(city);

        // Demo: roads around central hex – place line centered on each edge midpoint
        // radial offset to edge midpoint = inradius = hexSize * sqrt(3)/2
        double radial = hexSize * Math.sqrt(3) / 2;
        double[] edgeAngles = {0, 60, 120, 180, 240, 300};
        for (double angle : edgeAngles) {
            double rad = Math.toRadians(angle);
            double mx = centralCx + radial * Math.cos(rad);
            double my = centralCy + radial * Math.sin(rad);
            RoadComponent road = roadProvider.get();
            road.setLength(hexSize);
            road.setWidth(hexSize * 0.25);
            road.setOrientationDeg(angle + 90);
            road.render();
            road.setLayoutX(mx);
            road.setLayoutY(my);
            boardPane.getChildren().add(road);
        }
    }

    private static List<Tile> generateStaticTiles() {
        int radius = 2;
        TileType[] types = { TileType.FOREST, TileType.FIELDS, TileType.HILLS,
                             TileType.MOUNTAINS, TileType.PASTURE, TileType.DESERT };
        int[] tokens = {5, 2, 6, 3, 8, 10, 9, 12, 11, 4, 8, 10, 9, 4, 5, 6, 3, 11, 0};
        List<Tile> list = new ArrayList<>();
        int ti = 0, tok = 0;
        for (int x = -radius; x <= radius; x++) {
            for (int y = Math.max(-radius, -x - radius);
                 y <= Math.min(radius, -x + radius); y++) {
                int z = -x - y;
                TileType t = types[ti++ % types.length];
                int token = tokens[tok++ % tokens.length];
                list.add(new Tile(x, y, z, t, token));
            }
        }
        return list;
    }
}