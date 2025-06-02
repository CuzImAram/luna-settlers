package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.controller.ingame.components.SettlementComponent;
import de.uniks.stp25.settletp.model.Tile;
import java.util.ArrayList;
import java.util.List;
import javafx.scene.layout.Pane;
import de.uniks.stp25.settletp.controller.ingame.components.CityComponent;
import javax.inject.Provider;

/**
 * Utility class that encapsulates the board rendering logic: computing layout, creating, and
 * placing tile and element components.
 */
public final class BoardRenderer {

    private BoardRenderer() {
        // util class
    }

    /**
     * Renders the given list of tiles onto the supplied {@link Pane}. The caller is responsible for
     * providing a complete list of tiles (e.g. acquired through the REST service). No fallback to
     * locally generated demo data is performed anymore – this method always relies on the supplied
     * tiles.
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
        if (hexSize < 5) {
            hexSize = 5;
        }
        double hexWidth = Math.sqrt(3) * hexSize;

        class RenderInfo {

            final Tile tile;
            final double cx, cy;

            RenderInfo(Tile t, double x, double y) {
                tile = t;
                cx = x;
                cy = y;
            }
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
            if (cx < minX) {
                minX = cx;
            }
            if (cy < minY) {
                minY = cy;
            }
            if (cx > maxX) {
                maxX = cx;
            }
            if (cy > maxY) {
                maxY = cy;
            }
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

        /* ----------------------------------------------------
         * Generate hitboxes for ALL vertices and edges across the supplied tile list so that every
         * interactive location is present from the very beginning. Duplicates between neighbouring
         * tiles are merged by quantising the calculated pixel positions.
         * -------------------------------------------------- */

        // helper containers
        class VertexInfo {
            final double x, y;
            VertexInfo(double x, double y) { this.x = x; this.y = y; }
        }
        class EdgeInfo {
            final double x, y, orientation;
            EdgeInfo(double x, double y, double orientation) {
                this.x = x; this.y = y; this.orientation = orientation; }
        }

        java.util.Map<String, VertexInfo> vertices = new java.util.HashMap<>();
        java.util.Map<String, EdgeInfo> edges = new java.util.HashMap<>();

        double radialEdge = hexSize * Math.sqrt(3) / 2; // distance centre -> edge midpoint

        for (RenderInfo info : renderInfos) {
            double cx = info.cx + offsetX;
            double cy = info.cy + offsetY;

            // --- vertices (corners) ---
            for (int i = 0; i < 6; i++) {
                double angleDeg = -30 + i * 60;
                double rad = Math.toRadians(angleDeg);
                double vx = cx + hexSize * Math.cos(rad);
                double vy = cy + hexSize * Math.sin(rad);

                String key = String.format("%d_%d", Math.round(vx), Math.round(vy));
                vertices.putIfAbsent(key, new VertexInfo(vx, vy));
            }

            // --- edges (midpoints) ---
            for (int i = 0; i < 6; i++) {
                double angleDeg = i * 60;
                double rad = Math.toRadians(angleDeg);
                double ex = cx + radialEdge * Math.cos(rad);
                double ey = cy + radialEdge * Math.sin(rad);

                double orientation = (angleDeg + 90) % 180; // normalised to 0-179°
                if (orientation < 0) orientation += 180;

                String key = String.format("%d_%d_%d", Math.round(ex), Math.round(ey),
                    Math.round(orientation));
                edges.putIfAbsent(key, new EdgeInfo(ex, ey, orientation));
            }
        }

        // Create road hitboxes for every edge (added first so buildings appear on top)
        double roadWidth = hexSize * 0.18;
        for (EdgeInfo e : edges.values()) {
            RoadComponent rc = roadProvider.get();
            rc.setLength(hexSize);
            rc.setWidth(roadWidth);
            rc.setOrientationDeg(e.orientation);
            rc.setShowRoad(false);
            rc.setShowHitbox(false);
            rc.render();
            rc.setLayoutX(e.x);
            rc.setLayoutY(e.y);
            boardPane.getChildren().add(rc);
        }

        // Create building hitboxes for every vertex – added after roads so they render above
        double buildingBase = hexSize * 0.28;
        for (VertexInfo v : vertices.values()) {
            SettlementComponent bc = settlementProvider.get();
            bc.setBuildingType(de.uniks.stp25.settletp.model.enums.BuildingType.NONE);
            bc.setBaseSize(buildingBase);
            bc.setShowBuilding(false);
            bc.setShowHitbox(false);
            bc.render();
            bc.setLayoutX(v.x);
            bc.setLayoutY(v.y);
            boardPane.getChildren().add(bc);
        }
    }
}