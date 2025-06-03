package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.ingame.components.BuildingComponent;
import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.util.HexGridUtil;
import de.uniks.stp25.settletp.util.HexGridUtil.Axial;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.geometry.Point2D;
import javafx.scene.layout.Pane;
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
    /**
     * Render the map including all interactive hitboxes as well as already present buildings and
     * roads that are supplied via the {@code buildings} list. The list can be obtained directly
     * from {@link de.uniks.stp25.settletp.model.cache.ActiveGameCache#getBuildings()} and therefore
     * stays in sync with the server via WebSocket updates. Every invocation recreates the complete
     * board so callers can simply call this method again whenever the list changes.
     */
    public static void renderBoard(Pane boardPane,
                                   List<Tile> tiles,
                                   List<de.uniks.stp25.settletp.model.Building> buildings,
                                   Provider<HexTileComponent> tileProvider,
                                   Provider<BuildingComponent> buildingProvider,
                                   Provider<RoadComponent> roadProvider) {
        boardPane.getChildren().clear();

        if (tiles == null || tiles.isEmpty()) {
            // Nothing to render (yet).
            return;
        }

        int radius = 2;
        // Board radius of the standard Catan map is 2. The number of columns / rows is
        // therefore 5 (radius * 2 + 1). We use this to estimate a suitable hex size that fits
        // into the current Pane. The exact same logic as before is retained – only the variable
        // names were adapted to emphasise their meaning.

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
            final double cx, cy; // pixel coordinates of the tile centre (before global offset)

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
            // Tiles are stored in cube coordinates (x,y,z) with x + y + z = 0. The axial
            // coordinate system used by HexGridUtil is compatible: q = x, r = z.

            Axial axial = new Axial(tile.x(), tile.z());
            Point2D pixel = HexGridUtil.axialToPixel(axial, hexSize);

            double cx = pixel.getX();
            double cy = pixel.getY();

            renderInfos.add(new RenderInfo(tile, cx, cy));

            // Track extrema to later centre the whole board inside the Pane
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

            VertexInfo(double x, double y) {
                this.x = x;
                this.y = y;
            }
        }
        class EdgeInfo {

            final double x, y, orientation;

            EdgeInfo(double x, double y, double orientation) {
                this.x = x;
                this.y = y;
                this.orientation = orientation;
            }
        }

        Map<String, VertexInfo> vertices = new HashMap<>();
        Map<String, EdgeInfo> edges = new HashMap<>();

        for (RenderInfo info : renderInfos) {
            double cx = info.cx + offsetX;
            double cy = info.cy + offsetY;

            Point2D center = new Point2D(cx, cy);

            // --- vertices (corners) ---
            javafx.geometry.Point2D[] corners = HexGridUtil.getHexCorners(center, hexSize);
            for (javafx.geometry.Point2D corner : corners) {
                double vx = corner.getX();
                double vy = corner.getY();
                String key = String.format("%d_%d", Math.round(vx), Math.round(vy));
                vertices.putIfAbsent(key, new VertexInfo(vx, vy));
            }

            // --- edges (midpoints) ---
            for (int edgeIdx = 0; edgeIdx < 6; edgeIdx++) {
                Point2D edgeCenter = HexGridUtil.getEdgeCenter(center, hexSize,
                    edgeIdx);
                double ex = edgeCenter.getX();
                double ey = edgeCenter.getY();

                double orientation = (edgeIdx * 60 + 90) % 180; // normalised to 0-179°

                String key = String.format("%d_%d_%d", Math.round(ex), Math.round(ey),
                    Math.round(orientation));
                edges.putIfAbsent(key, new EdgeInfo(ex, ey, orientation));
            }
        }

        // Create road hitboxes for every edge (added first so buildings appear on top)
        // The road hitbox should be slightly thicker than the corner outlines (~1.5px) but
        // visually slimmer than before. We aim for roughly 8 % of the hex radius.
        double roadWidth = hexSize * 0.08;
        boolean showOutline = true; // TEMP: enable hitbox outlines for debugging

        for (EdgeInfo e : edges.values()) {
            RoadComponent rc = roadProvider.get();
            rc.configureAsHitbox(hexSize, roadWidth, e.orientation, showOutline);
            rc.setLayoutX(e.x);
            rc.setLayoutY(e.y);
            boardPane.getChildren().add(rc);
        }

        // Create building hitboxes for every vertex – added after roads so they render above
        double buildingBase = hexSize * 0.28;
        for (VertexInfo v : vertices.values()) {
            BuildingComponent bc = buildingProvider.get();
            bc.configureAsHitbox(buildingBase, showOutline);
            bc.setLayoutX(v.x);
            bc.setLayoutY(v.y);
            boardPane.getChildren().add(bc);
        }

        /* ----------------------------------------------------
         * Render already existing buildings / roads supplied by server state so that the local
         * board view stays in sync with the authoritative game state.
         * -------------------------------------------------- */

        if (buildings != null && !buildings.isEmpty()) {
            for (de.uniks.stp25.settletp.model.Building b : buildings) {
                // Pixel center of the owning tile
                Axial axial = new Axial(b.x(), b.z());
                Point2D tileCenter = HexGridUtil.axialToPixel(axial, hexSize);
                double cx = tileCenter.getX() + offsetX;
                double cy = tileCenter.getY() + offsetY;

                switch (b.type()) {
                    case ROAD -> {
                        int edgeIdx = b.side();
                        Point2D edgeCenter = HexGridUtil.getEdgeCenter(new Point2D(cx, cy), hexSize, edgeIdx);
                        double orientation = (edgeIdx * 60 + 90) % 180;

                        RoadComponent rc = roadProvider.get();
                        rc.configureAsRoad(hexSize, roadWidth, orientation);
                        rc.setLayoutX(edgeCenter.getX());
                        rc.setLayoutY(edgeCenter.getY());
                        boardPane.getChildren().add(rc);
                    }
                    case SETTLEMENT, CITY -> {
                        int cornerIdx = b.side();
                        Point2D corner = HexGridUtil.getHexCorners(new Point2D(cx, cy), hexSize)[cornerIdx % 6];

                        BuildingComponent bcPlaced = buildingProvider.get();
                        BuildingType bt =
                                (b.type() == BuildingEnum.CITY)
                                        ? BuildingType.CITY
                                        : BuildingType.SETTLEMENT;

                        bcPlaced.configureAsBuilding(bt, buildingBase);
                        bcPlaced.setLayoutX(corner.getX());
                        bcPlaced.setLayoutY(corner.getY());
                        boardPane.getChildren().add(bcPlaced);
                    }
                }
            }
        }
    }
}