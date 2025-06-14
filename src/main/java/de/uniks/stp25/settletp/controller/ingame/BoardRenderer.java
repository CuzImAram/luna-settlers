package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.ingame.components.BuildingComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexGridUtil;
import de.uniks.stp25.settletp.util.HexGridUtil.Axial;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javafx.geometry.Point2D;
import javafx.scene.control.Alert;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import javax.inject.Provider;

/**
 * Utility class that encapsulates the board rendering logic: computing layout, creating, and
 * placing tile and element components.
 */
public final class BoardRenderer {

    public static final AppLogger log = AppLogger.of(BoardRenderer.class);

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
    /**
     * Convenience overload that derives the hex size automatically from the available pane size –
     * this preserves the previous public API for callers that are not yet migrated to the new
     * {@code BoardGeometryService}.  Internally delegates to the new variant that receives the
     * exact hex size explicitly so both the layout calculation and the tile components use the
     * exact same value.
     */
    public static void renderBoard(Pane boardPane,
        List<Tile> tiles,
        List<de.uniks.stp25.settletp.model.Building> buildings,
        java.util.List<de.uniks.stp25.settletp.model.Player> players,
        Provider<HexTileComponent> tileProvider,
        Provider<BuildingComponent> buildingProvider,
        Provider<RoadComponent> roadProvider) {

        int radius = 2;
        int cols = radius * 2 + 1;
        int rows = cols;

        double maxHexSizeByWidth = boardPane.getWidth() / (Math.sqrt(3) * (cols - 0.5));
        double maxHexSizeByHeight = boardPane.getHeight() / (2 + 1.5 * (rows - 1));

        double autoHexSize = Math.min(maxHexSizeByWidth, maxHexSizeByHeight);
        if (autoHexSize < 5) {
            autoHexSize = 5;
        }

        // default call without preview using the calculated hex size
        renderBoard(boardPane, tiles, buildings, players,
            false, null, null,
            tileProvider, buildingProvider, roadProvider,
            autoHexSize);
    }

    /**
     * Extended renderBoard that supports an optional hover preview for roads.
     */
    /**
     * Primary render method that operates on an explicit hex size.  Callers are expected to ensure
     * that the supplied {@code hexSize} is also propagated to all tile components (either via the
     * new {@link de.uniks.stp25.settletp.services.BoardGeometryService} binding or by invoking
     * {@link HexTileComponent#setHexSize(double)} before {@link HexTileComponent#render()} is
     * called).  This guarantees that the visual size of each tile matches the logical positions
     * calculated here so no visible gaps occur.
     */
    public static void renderBoard(Pane boardPane,
        List<Tile> tiles,
        List<de.uniks.stp25.settletp.model.Building> buildings,
        java.util.List<de.uniks.stp25.settletp.model.Player> players,
        boolean enableRoadPreview,
        javafx.scene.paint.Color previewColor,
        java.util.function.Consumer<int[]> roadClickHandler,
        Provider<HexTileComponent> tileProvider,
        Provider<BuildingComponent> buildingProvider,
        Provider<RoadComponent> roadProvider,
        double hexSize) {
        boardPane.getChildren().clear();

        log.info("Render", "Board with {} tiles, {} buildings, {} players",
            tiles != null ? tiles.size() : 0,
            buildings != null ? buildings.size() : 0,
            players != null ? players.size() : 0);

        if (tiles == null || tiles.isEmpty()) {
            // Nothing to render (yet).
            return;
        }

        /* ----------------------------------------------------
         * Create a lookup table so we can resolve a player's chosen colour from their user ID.
         * The REST API (and therefore the Player record) stores colours as strings – typically
         * either CSS colour names or hex values (e.g. "#ff0000"). We convert those into
         * javafx.scene.paint.Color instances once and reuse them for every building/road below.
         * -------------------------------------------------- */

        java.util.Map<String, Color> ownerColorMap = new java.util.HashMap<>();
        if (players != null) {
            for (Player p : players) {
                if (p == null) {
                    continue;
                }
                String colorStr = p.color();
                if (colorStr == null || colorStr.isBlank()) {
                    colorStr = "red"; // fallback default if server provided none
                }
                try {
                    Color c = Color.web(colorStr);
                    ownerColorMap.put(p.userId(), c);
                } catch (IllegalArgumentException ex) {
                    // Unknown format – fallback to red so it's always visible
                    ownerColorMap.put(p.userId(), Color.RED);
                }
            }
        }

        int radius = 2;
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

            // --- DEV MODE: add coordinate label below the tile centre -----------------
            if (de.uniks.stp25.settletp.Constants.DEV_MODE) {
                javafx.scene.text.Text txt = new javafx.scene.text.Text(
                    String.format("(%d,%d,%d)", info.tile.x(), info.tile.y(), info.tile.z()));
                txt.setMouseTransparent(true);
                txt.setStyle("-fx-font-size: 9px; -fx-fill: white;");
                // Center horizontally below tile number token
                txt.applyCss();
                double w = txt.getLayoutBounds().getWidth();
                double h = txt.getLayoutBounds().getHeight();
                txt.setLayoutX(info.cx + offsetX - w / 2);
                txt.setLayoutY(info.cy + offsetY + hexSize * 0.55 + h / 2);
                boardPane.getChildren().add(txt);
            }
        }

        /* ----------------------------------------------------
         * Generate hitboxes for building vertices (top and bottom) and edges for each hexagon
         * (only its three own edges). No merging across tile boundaries.
         * -------------------------------------------------- */

        // helper containers
        class VertexInfo {

            final double x, y; // pixel center
            final int tx, ty, tz; // cube coords of tile
            final int cornerIdx; // 0 or 3

            VertexInfo(double x, double y, int tx, int ty, int tz, int cornerIdx) {
                this.x = x;
                this.y = y;
                this.tx = tx;
                this.ty = ty;
                this.tz = tz;
                this.cornerIdx = cornerIdx;
            }
        }

        class EdgeInfo {

            final double x, y, orientation; // pixel center & orientation
            final int tx, ty, tz; // cube coords of tile
            final int edgeIdx; // internal edge index (1,3,5)

            EdgeInfo(double x, double y, double orientation, int tx, int ty, int tz, int edgeIdx) {
                this.x = x;
                this.y = y;
                this.orientation = orientation;
                this.tx = tx;
                this.ty = ty;
                this.tz = tz;
                this.edgeIdx = edgeIdx;
            }
        }

        Map<String, VertexInfo> vertices = new HashMap<>();
        List<EdgeInfo> edges = new ArrayList<>();

        // Helper to ensure unique edge hitboxes only once for each board edge
        java.util.Set<String> edgeKeys = new java.util.HashSet<>();

        for (RenderInfo info : renderInfos) {
            double cx = info.cx + offsetX;
            double cy = info.cy + offsetY;

            Point2D center = new Point2D(cx, cy);

            /* ------------------------------- vertices ----------------------------------- */
            // Handle all six corners but map them so that every unique board vertex is represented
            // exactly once using a valid API side (0 or 6). Depending on the corner, this may
            // require referencing one of the adjacent hexes (which might be outside the loaded
            // tile list) so that the chosen corner index is either 0 (top) or 3 (bottom).

            javafx.geometry.Point2D[] corners = HexGridUtil.getHexCorners(center, hexSize);

            for (int cornerIdx = 0; cornerIdx < 6; cornerIdx++) {
                javafx.geometry.Point2D corner = corners[cornerIdx];
                double vx = corner.getX();
                double vy = corner.getY();
                String key = String.format("%d_%d", Math.round(vx), Math.round(vy));

                // Already processed via another tile -> skip
                if (vertices.containsKey(key)) {
                    continue;
                }

                // Determine which tile coordinate and corner index (0 or 3) to use so that the
                // resulting side value is valid (0 or 6).
                int targetCornerIdx; // 0 or 3
                int targetTileX, targetTileY, targetTileZ;

                if (cornerIdx == 0 || cornerIdx == 3) {
                    // Already valid – keep current tile and corner index
                    targetCornerIdx = cornerIdx;
                    targetTileX = info.tile.x();
                    targetTileY = info.tile.y();
                    targetTileZ = info.tile.z();
                } else {
                    // Map other corner indices to a neighbouring tile where the same vertex is
                    // represented as top (0) or bottom (3).

                    // Offsets for axial coordinates (q,r) in clockwise order starting at East (0)
                    de.uniks.stp25.settletp.util.HexGridUtil.Axial[] dirs =
                        new de.uniks.stp25.settletp.util.HexGridUtil.Axial[]{
                            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(+1, 0),  // 0: E
                            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(+1, -1), // 1: NE
                            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(0, -1),  // 2: NW
                            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(-1, 0),  // 3: W
                            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(-1, +1), // 4: SW
                            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(0, +1)   // 5: SE
                        };

                    // Determine neighbour direction + target corner based on the current corner
                    // index. The mapping was derived empirically so that each vertex ends up with
                    // a valid API side (0 or 6).
                    int dir;  // neighbour direction index 0..5
                    if (cornerIdx == 1) {
                        dir = 5;            // SE
                        targetCornerIdx = 3; // bottom
                    } else if (cornerIdx == 2) {
                        dir = 1;            // NE
                        targetCornerIdx = 0; // top
                    } else if (cornerIdx == 4) {
                        dir = 2;            // NW
                        targetCornerIdx = 0; // top
                    } else { // cornerIdx == 5
                        dir = 4;            // SW
                        targetCornerIdx = 3; // bottom
                    }

                    de.uniks.stp25.settletp.util.HexGridUtil.Axial axial =
                        new de.uniks.stp25.settletp.util.HexGridUtil.Axial(info.tile.x(),
                            info.tile.z());
                    de.uniks.stp25.settletp.util.HexGridUtil.Axial neighbour =
                        de.uniks.stp25.settletp.util.HexGridUtil.getNeighbors(axial).get(dir);

                    int tx = neighbour.q;
                    int tz = neighbour.r;
                    int ty = -tx - tz;

                    targetTileX = tx;
                    targetTileY = ty;
                    targetTileZ = tz;
                }

                vertices.putIfAbsent(key,
                    new VertexInfo(vx, vy, targetTileX, targetTileY, targetTileZ, targetCornerIdx));
            }

            /* ------------------------------- edges -------------------------------------- */
            // Handle all six edges but map them so that each unique road position is represented
            // exactly once using a valid API side (3, 7, or 11). Similar to the vertex handling
            // above, this may require referencing the neighbouring tile for the “invalid” edge
            // indices 0, 2, 4.

            for (int edgeIdx = 0; edgeIdx < 6; edgeIdx++) {
                Point2D edgeCenter = HexGridUtil.getEdgeCenter(center, hexSize, edgeIdx);
                double ex = edgeCenter.getX();
                double ey = edgeCenter.getY();

                // Use the two adjacent corners to derive the line orientation (regardless of which
                // tile/edgeIndex will finally be used for the userData).
                Point2D a = corners[edgeIdx];
                Point2D b = corners[(edgeIdx + 1) % 6];
                double orientation = Math.toDegrees(
                    Math.atan2(b.getY() - a.getY(), b.getX() - a.getX()));

                // Slightly move the edge center outward along its normal so the road preview and
                // placed road line lie perfectly centred on the visible hex border. This mirrors
                // the previous behaviour where adjustments were only required for edgeIdx 3 & 5.
                // We keep the same logic for those two indices so the visual appearance stays
                // unchanged.
                if (edgeIdx == 3 || edgeIdx == 5) {
                    double normalX = -Math.sin(Math.toRadians(orientation));
                    double normalY = Math.cos(Math.toRadians(orientation));
                    double shift = HexTileComponent.strokeWidth(hexSize) / 2.0;
                    if (edgeIdx == 3) {
                        shift = -shift;
                    }
                    ex += normalX * shift;
                    ey += normalY * shift;
                }

                // Determine which tile coordinate and edge index (1,3,5) to use.
                int targetEdgeIdx;
                int targetTileX, targetTileY, targetTileZ;

                if (edgeIdx == 1 || edgeIdx == 3 || edgeIdx == 5) {
                    // Already valid – keep current tile
                    targetEdgeIdx = edgeIdx;
                    targetTileX = info.tile.x();
                    targetTileY = info.tile.y();
                    targetTileZ = info.tile.z();
                } else {
                    // edgeIdx 0,2,4 → use neighbour tile in that direction and the opposite edge
                    // (edgeIdx + 3) % 6, which is guaranteed to be in {1,3,5}
                    int dir = Math.floorMod(1 - edgeIdx, 6); // neighbor direction matching this edge
                    de.uniks.stp25.settletp.util.HexGridUtil.Axial axial =
                        new de.uniks.stp25.settletp.util.HexGridUtil.Axial(info.tile.x(),
                            info.tile.z());
                    de.uniks.stp25.settletp.util.HexGridUtil.Axial neighbour =
                        de.uniks.stp25.settletp.util.HexGridUtil.getNeighbors(axial).get(dir);

                    int tx = neighbour.q;
                    int tz = neighbour.r;
                    int ty = -tx - tz;

                    targetTileX = tx;
                    targetTileY = ty;
                    targetTileZ = tz;
                    targetEdgeIdx = (edgeIdx + 3) % 6; // now 1,3,5
                }

                // Deduplicate – if we already added an edge at this pixel centre, skip.
                String eKey = String.format("%d_%d", Math.round(ex), Math.round(ey));
                if (!edgeKeys.add(eKey)) {
                    continue;
                }

                edges.add(new EdgeInfo(ex, ey, orientation,
                    targetTileX, targetTileY, targetTileZ, targetEdgeIdx));
            }
        }

        // Create road hitboxes for every edge (added first so buildings appear on top)
        // The road hitbox and lines should use the same width as the hex border
        double roadLength = hexSize; // keep previous length (radius) as visual line length
        double roadWidth = HexTileComponent.strokeWidth(hexSize);
        boolean showOutline = false;

        // Pre-compute occupied road keys so previews are not shown there
        java.util.Set<String> occupiedRoadKeys = new java.util.HashSet<>();
        if (buildings != null) {
            for (de.uniks.stp25.settletp.model.Building b : buildings) {
                if (b.type() == BuildingEnum.ROAD) {
                    occupiedRoadKeys.add(
                        String.format("%d_%d_%d_%d", b.x(), b.y(), b.z(), b.side()));
                }
            }
        }

        for (EdgeInfo e : edges) {
            int apiSide = HexGridUtil.edgeIndexToApiSide(e.edgeIdx);
            boolean validRoad = apiSide >= 0;

            RoadComponent rc = roadProvider.get();
            rc.configureAsHitbox(roadLength, roadWidth, e.orientation, showOutline);
            rc.setLayoutX(e.x);
            rc.setLayoutY(e.y);
            rc.setUserData(new int[]{e.tx, e.ty, e.tz, apiSide});

            // Debug mode: show hitbox outlines for all edges and click for info
            if (showOutline) {
                rc.setInteractHandler(evt -> {
                    Alert info = new Alert(Alert.AlertType.INFORMATION);
                    info.setTitle("Edge Info");
                    info.setHeaderText(
                        String.format("Edge side %d of tile (%d,%d,%d)", apiSide, e.tx, e.ty,
                            e.tz));
                    info.setContentText(
                        String.format("Cube: (%d,%d,%d)", e.tx, e.ty, e.tz));
                    info.show();
                });
                boardPane.getChildren().add(rc);
                continue;
            }
            // In normal mode, only render road edges (3, 7, 11 o'clock)
            if (!validRoad) {
                continue;
            }
            String key = String.format("%d_%d_%d_%d", e.tx, e.ty, e.tz, apiSide);
            boolean occupied = occupiedRoadKeys.contains(key);

            if (enableRoadPreview && !occupied) {
                rc.enablePreview(previewColor != null ? previewColor : Color.LIGHTGRAY);
            }

            final boolean isOccupiedFinal = occupied;
            rc.setInteractHandler(evt -> {
                if (!isOccupiedFinal && enableRoadPreview && roadClickHandler != null) {
                    roadClickHandler.accept(new int[]{e.tx, e.ty, e.tz, apiSide});
                } else {
                    Alert info = new Alert(Alert.AlertType.INFORMATION);
                    info.setTitle("Road");
                    info.setHeaderText(
                        String.format("Edge side %d of tile (%d,%d,%d)", apiSide, e.tx, e.ty,
                            e.tz));
                    info.setContentText((isOccupiedFinal ? "Occupied road" : "Free road") +
                        "\nCube: " + e.tx + "," + e.ty + "," + e.tz);
                    info.show();
                }
            });

            boardPane.getChildren().add(rc);

            // DEV MODE: coordinate label for road edge
            if (de.uniks.stp25.settletp.Constants.DEV_MODE) {
                javafx.scene.text.Text txt = new javafx.scene.text.Text(
                    String.format("(%d,%d,%d|%d)", e.tx, e.ty, e.tz, apiSide));
                txt.setMouseTransparent(true);
                txt.setStyle("-fx-font-size: 8px; -fx-fill: yellow;");
                txt.applyCss();
                double w = txt.getLayoutBounds().getWidth();
                double h = txt.getLayoutBounds().getHeight();
                txt.setLayoutX(e.x - w / 2);
                txt.setLayoutY(e.y + h / 2); // center vertically on edge centre
                boardPane.getChildren().add(txt);
            }
        }

        // Create building hitboxes for every vertex – added after roads so they render above
        double buildingBase = hexSize * 0.28;
        for (VertexInfo v : vertices.values()) {
            BuildingComponent bc = buildingProvider.get();
            bc.configureAsHitbox(buildingBase, showOutline);
            bc.setLayoutX(v.x);
            bc.setLayoutY(v.y);
            bc.setUserData(new int[]{v.tx, v.ty, v.tz, v.cornerIdx});
            if (showOutline) {
                bc.setInteractHandler(evt -> {
                    Alert info = new Alert(Alert.AlertType.INFORMATION);
                    info.setTitle("Building Vertex Info");
                    info.setHeaderText(
                        String.format("Corner %d of tile (%d,%d,%d)",
                            v.cornerIdx, v.tx, v.ty, v.tz));
                    int apiSide = de.uniks.stp25.settletp.util.HexGridUtil.cornerIndexToApiSide(
                        v.cornerIdx);
                    info.setContentText(String.format("Side: %d", apiSide));
                    info.show();
                });
            }
            boardPane.getChildren().add(bc);

            if (de.uniks.stp25.settletp.Constants.DEV_MODE) {
                int apiSide = de.uniks.stp25.settletp.util.HexGridUtil.cornerIndexToApiSide(v.cornerIdx);
                javafx.scene.text.Text txt = new javafx.scene.text.Text(
                    String.format("(%d,%d,%d|%d)", v.tx, v.ty, v.tz, apiSide));
                txt.setMouseTransparent(true);
                txt.setStyle("-fx-font-size: 8px; -fx-fill: cyan;");
                txt.applyCss();
                double w = txt.getLayoutBounds().getWidth();
                double h = txt.getLayoutBounds().getHeight();
                txt.setLayoutX(v.x - w / 2);
                txt.setLayoutY(v.y + h / 2);
                boardPane.getChildren().add(txt);
            }
        }

        /* ----------------------------------------------------
         * Render already existing buildings / roads supplied by server state so that the local
         * board view stays in sync with the authoritative game state.
         * -------------------------------------------------- */

        if (buildings != null && !buildings.isEmpty()) {
            java.util.List<de.uniks.stp25.settletp.model.Building> roadList = new java.util.ArrayList<>();
            java.util.List<de.uniks.stp25.settletp.model.Building> vertexList = new java.util.ArrayList<>();

            for (de.uniks.stp25.settletp.model.Building b : buildings) {
                if (b.type() == BuildingEnum.ROAD) {
                    roadList.add(b);
                } else {
                    vertexList.add(b);
                }
            }

            // ---- render roads first (below settlements/cities) ----
            for (de.uniks.stp25.settletp.model.Building b : roadList) {
                Axial axial = new Axial(b.x(), b.z());
                Point2D tileCenter = HexGridUtil.axialToPixel(axial, hexSize);
                Point2D center = new Point2D(tileCenter.getX() + offsetX,
                    tileCenter.getY() + offsetY);

                int edgeIdx = HexGridUtil.apiSideToEdgeIndex(b.side());
                if (edgeIdx < 0) {
                    continue; // ignore unsupported road sides
                }
                Point2D[] corners2 = HexGridUtil.getHexCorners(center, hexSize);
                Point2D a2 = corners2[edgeIdx];
                Point2D b2 = corners2[(edgeIdx + 1) % 6];
                double orientation2 = Math.toDegrees(
                    Math.atan2(b2.getY() - a2.getY(), b2.getX() - a2.getX())
                );
                Point2D edgeCenter2 = HexGridUtil.getEdgeCenter(center, hexSize, edgeIdx);
                if (edgeIdx == 3 || edgeIdx == 5) {
                    double normalX2 = -Math.sin(Math.toRadians(orientation2));
                    double normalY2 = Math.cos(Math.toRadians(orientation2));
                    double shift2 = HexTileComponent.strokeWidth(hexSize) / 2.0;
                    if (edgeIdx == 3) {
                        shift2 = -shift2;
                    }
                    edgeCenter2 = new Point2D(edgeCenter2.getX() + normalX2 * shift2,
                        edgeCenter2.getY() + normalY2 * shift2);
                }

                RoadComponent rc = roadProvider.get();
                Color ownerColor = ownerColorMap.getOrDefault(b.owner(), Color.GREY);
                rc.configureAsRoad(roadLength, roadWidth, orientation2, ownerColor);
                rc.setLayoutX(edgeCenter2.getX());
                rc.setLayoutY(edgeCenter2.getY());
                // Attach click handler to show road information on demand
                int tx = b.x();
                int tz = b.z();
                int ty = -tx - tz;
                int side = b.side();
                rc.setUserData(new int[]{tx, ty, tz, side});
                rc.setInteractHandler(evt -> {
                    Alert info = new Alert(Alert.AlertType.INFORMATION);
                    info.setTitle("Road Info");
                    info.setHeaderText(String.format("Road at cube (%d,%d,%d)", tx, ty, tz));
                    info.setContentText(String.format("Side: %d", side));
                    info.show();
                });
                boardPane.getChildren().add(rc);
            }

            // ---- render settlements/cities afterwards so they appear on top ----
            for (de.uniks.stp25.settletp.model.Building b : vertexList) {
                Axial axial = new Axial(b.x(), b.z());
                Point2D tileCenter = HexGridUtil.axialToPixel(axial, hexSize);
                double cx = tileCenter.getX() + offsetX;
                double cy = tileCenter.getY() + offsetY;

                int cornerIdx = HexGridUtil.apiSideToCornerIndex(b.side());
                Point2D corner = HexGridUtil.getHexCorners(new Point2D(cx, cy), hexSize)[cornerIdx
                    % 6];

                BuildingComponent bcPlaced = buildingProvider.get();
                BuildingType bt =
                    (b.type() == BuildingEnum.CITY) ? BuildingType.CITY : BuildingType.SETTLEMENT;

                Color ownerColor = ownerColorMap.getOrDefault(b.owner(), Color.GREY);
                bcPlaced.configureAsBuilding(bt, buildingBase, ownerColor);
                bcPlaced.setLayoutX(corner.getX());
                bcPlaced.setLayoutY(corner.getY());
                bcPlaced.setInteractHandler(evt -> {
                    Alert info = new Alert(Alert.AlertType.INFORMATION);
                    info.setTitle("Building Info");
                    info.setHeaderText(
                        String.format("%s at cube (%d,%d,%d)", bt, b.x(), b.y(), b.z()));
                    info.setContentText(
                        String.format("Side: %d", b.side()));
                    info.show();
                });
                boardPane.getChildren().add(bcPlaced);
            }
        }
    }

    /* ------------------------------------------------------------------
     * Backwards-compatibility: original extended renderBoard signature without explicit hexSize.
     * Internally forwards to the new superset API using an auto-calculated size so existing code
     * continues to compile without modification.
     * ---------------------------------------------------------------- */

    public static void renderBoard(Pane boardPane,
        List<Tile> tiles,
        List<de.uniks.stp25.settletp.model.Building> buildings,
        java.util.List<de.uniks.stp25.settletp.model.Player> players,
        boolean enableRoadPreview,
        javafx.scene.paint.Color previewColor,
        java.util.function.Consumer<int[]> roadClickHandler,
        Provider<HexTileComponent> tileProvider,
        Provider<BuildingComponent> buildingProvider,
        Provider<RoadComponent> roadProvider) {

        int radius = 2;
        int cols = radius * 2 + 1;
        int rows = cols;

        double maxHexSizeByWidth = boardPane.getWidth() / (Math.sqrt(3) * (cols - 0.5));
        double maxHexSizeByHeight = boardPane.getHeight() / (2 + 1.5 * (rows - 1));

        double autoHexSize = Math.min(maxHexSizeByWidth, maxHexSizeByHeight);
        if (autoHexSize < 5) {
            autoHexSize = 5;
        }

        renderBoard(boardPane, tiles, buildings, players,
            enableRoadPreview, previewColor, roadClickHandler,
            tileProvider, buildingProvider, roadProvider,
            autoHexSize);
    }
}