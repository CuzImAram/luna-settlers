package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.ingame.components.BuildingComponent;
import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexGridUtil;
import de.uniks.stp25.settletp.util.HexGridUtil.Axial;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import javafx.geometry.Point2D;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javax.inject.Provider;

/**
 * Optimised board renderer that keeps components in a cache and updates only what changed. In
 * addition to already placed roads / buildings, it also renders invisible road hitboxes so that the
 * existing preview logic (enablePreview on RoadComponent) keeps working.
 */
public final class BoardRendererOptimized {

    private BoardRendererOptimized() {
    }

    private static final AppLogger log = AppLogger.of(BoardRendererOptimized.class);

    private static final String CACHE_KEY = "__board_cache__";

    private static Cache cache(Pane pane) {
        return (Cache) pane.getProperties().computeIfAbsent(CACHE_KEY, k -> new Cache());
    }

    /* ------------------------------------------------------------------
     * Helper record + pre-calculation for roads
     * ---------------------------------------------------------------- */

    private static record Edge(int x, int y, int z, int edgeIdx, int apiSide) {
    }

    /** Returns a unique list of edges (1,3,5) across all tiles – each physical
     *  road exactly once. */
    private static List<Edge> calcEdges(List<Tile> tiles) {
        Map<String, Edge> uniq = new java.util.HashMap<>();

        if (tiles == null) {
            return List.of();
        }

        for (Tile t : tiles) {
            int x = t.x();
            int z = t.z();
            int y = -x - z;
            // Iterate all six edges so also border edges (0,2,4) are included. Canonical key
            // de-duplicates shared edges so each physical road is still processed exactly once.
            for (int edgeIdx = 0; edgeIdx < 6; edgeIdx++) {
                int apiSide = HexGridUtil.edgeIndexToApiSide(edgeIdx);
                Edge e = new Edge(x, y, z, edgeIdx, apiSide);

                // canonical key based solely on edgeIdx for correct deduplication (see InGameController)
                HexGridUtil.Axial axial = new HexGridUtil.Axial(x, z);
                HexGridUtil.Axial neigh = HexGridUtil.getNeighbors(axial).get(edgeIdx);
                int nx = neigh.q;
                int nz = neigh.r;
                int ny = -nx - nz;
                String a = x + "," + y + "," + z;
                String b = nx + "," + ny + "," + nz;
                if (a.compareTo(b) > 0) {
                    String tmp = a;
                    a = b;
                    b = tmp;
                }
                String canon = a + "|" + b;
                uniq.putIfAbsent(canon, e); // keep first occurrence
            }
        }
        return new java.util.ArrayList<>(uniq.values());
    }

    /**
     * Holds references to the already created JavaFX nodes keyed by their logical position so they
     * can be updated and reused between successive renders.
     */
    private static final class Cache {

        final Map<String, Node> tileNodes = new HashMap<>();
        final Map<String, RoadComponent> edgeNodes = new HashMap<>(); // both hitbox & placed road
        final Map<String, BuildingComponent> vertexNodes = new HashMap<>();
        double lastHexSize = -1;
    }

    /* ------------------------------------------------------------------
     * Primary public API (explicit hex size)
     * ---------------------------------------------------------------- */

    public static void renderBoard(
        Pane boardPane,
        List<Tile> tiles,
        List<Building> buildings,
        List<Player> players,
        Provider<HexTileComponent> tileProvider,
        Provider<BuildingComponent> buildingProvider,
        Provider<RoadComponent> roadProvider,
        double hexSize
    ) {
        if (tiles == null || tiles.isEmpty() || boardPane.getWidth() <= 0
            || boardPane.getHeight() <= 0) {
            return;
        }

        Cache c = cache(boardPane);

        /* ----------------------------- layout maths ------------------------------ */
        int radius = 2;
        double hexWidth = Math.sqrt(3) * hexSize;

        class Pos {

            final Tile tile;
            final double cx;
            final double cy;

            Pos(Tile t, double cx, double cy) {
                this.tile = t;
                this.cx = cx;
                this.cy = cy;
            }
        }

        List<Pos> positions = new java.util.ArrayList<>();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (Tile t : tiles) {
            Point2D pix = HexGridUtil.axialToPixel(new Axial(t.x(), t.z()), hexSize);
            positions.add(new Pos(t, pix.getX(), pix.getY()));
            if (pix.getX() < minX) {
                minX = pix.getX();
            }
            if (pix.getY() < minY) {
                minY = pix.getY();
            }
            if (pix.getX() > maxX) {
                maxX = pix.getX();
            }
            if (pix.getY() > maxY) {
                maxY = pix.getY();
            }
        }

        double boardPixelWidth = (maxX - minX) + hexWidth;
        double boardPixelHeight = (maxY - minY) + hexSize * 2;
        double offsetX = (boardPane.getWidth() - boardPixelWidth) / 2 - minX + hexWidth / 2;
        double offsetY = (boardPane.getHeight() - boardPixelHeight) / 2 - minY + hexSize;

        boolean hexSizeChanged = Double.compare(hexSize, c.lastHexSize) != 0;

        /* ----------------------------- tiles ------------------------------------ */
        Set<String> usedTileKeys = positions.stream().map(p -> keyTile(p.tile))
            .collect(Collectors.toSet());
        // cleanup removed
        c.tileNodes.keySet().removeIf(k -> {
            if (!usedTileKeys.contains(k)) {
                boardPane.getChildren().remove(c.tileNodes.get(k));
                return true;
            }
            return false;
        });

        for (Pos p : positions) {
            String k = keyTile(p.tile);
            HexTileComponent node;
            if (c.tileNodes.containsKey(k)) {
                node = (HexTileComponent) c.tileNodes.get(k);
            } else {
                node = tileProvider.get();
                node.setTile(p.tile);
                boardPane.getChildren().add(node);
                c.tileNodes.put(k, node);
            }
            if (hexSizeChanged) {
                node.setHexSize(hexSize);
                node.render();
            }
            node.setLayoutX(p.cx + offsetX - hexSize);
            node.setLayoutY(p.cy + offsetY - hexSize);
        }

        /* ---------------------- DEV-Mode: coordinate labels ----------------------- */
        if (de.uniks.stp25.settletp.Constants.DEV_MODE) {
            // Remove previously added dev labels (tiles, roads, vertices)
            boardPane.getChildren().removeIf(n -> Boolean.TRUE.equals(n.getProperties().get("devLabel")));

            for (Pos p : positions) {
                javafx.scene.text.Text lbl = new javafx.scene.text.Text(
                    String.format("(%d,%d,%d)", p.tile.x(), (-p.tile.x() - p.tile.z()),
                        p.tile.z()));
                lbl.getProperties().put("devLabel", Boolean.TRUE);
                lbl.setMouseTransparent(true);
                lbl.setStyle("-fx-font-size: 9px; -fx-fill: white;");
                lbl.applyCss();
                double w = lbl.getLayoutBounds().getWidth();
                double h = lbl.getLayoutBounds().getHeight();
                lbl.setLayoutX(p.cx + offsetX - w / 2);
                lbl.setLayoutY(p.cy + offsetY + hexSize * 0.55 + h / 2);
                boardPane.getChildren().add(lbl);
            }
        }

        /* ----------------------------- edge hitboxes + roads -------------------- */

        double roadLen = hexSize;
        double roadWidth = HexTileComponent.strokeWidth(hexSize);

        Map<String, Color> ownerColors = ownerColor(players);

        // quick lookup: welche Kanten sind schon bebaut?
        Set<String> occupiedEdgeKeys = new HashSet<>();
        if (buildings != null) {
            for (Building b : buildings) {
                if (b.type() == BuildingEnum.ROAD) {
                    occupiedEdgeKeys.add(canonicalRoadKey(b.x(), b.y(), b.z(), b.side()));
                }
            }
        }

        // Einmalige Berechnung: jedes physische Straßen-Segment genau einmal
        List<Edge> edges = calcEdges(tiles);

        Set<String> usedEdgeKeys = new HashSet<>();

        for (Edge e : edges) {
            String key = edgeKey(e.x(), e.y(), e.z(), e.apiSide());
            usedEdgeKeys.add(key);

            RoadComponent rc = c.edgeNodes.get(key);
            boolean newlyCreated = false;
            if (rc == null) {
                rc = roadProvider.get();
                boardPane.getChildren().add(rc);
                c.edgeNodes.put(key, rc);
                newlyCreated = true;
            }

            boolean occupied = occupiedEdgeKeys.contains(canonicalRoadKey(e.x(), e.y(), e.z(), e.apiSide()));
            boolean needReconf = newlyCreated || hexSizeChanged || (occupied != rc.isRoadVisible());

            if (needReconf) {
                Point2D tileCenter = HexGridUtil.axialToPixel(new HexGridUtil.Axial(e.x(), e.z()),
                    hexSize);
                tileCenter = new Point2D(tileCenter.getX() + offsetX, tileCenter.getY() + offsetY);

                Point2D edgeCenter = HexGridUtil.roadCenter(tileCenter, hexSize, e.edgeIdx(), roadWidth);
                double orientation = HexGridUtil.roadOrientationDeg(e.edgeIdx());

                rc.setInteractHandler(null);

                if (occupied) {
                    Color ownerCol = ownerColors.getOrDefault(
                        findOwner(buildings,
                            canonicalRoadKey(e.x(), e.y(), e.z(), e.apiSide())), Color.GREY);
                    rc.configureAsRoad(roadLen, roadWidth, orientation, ownerCol);
                } else {
                    rc.configureAsHitbox(roadLen, roadWidth, orientation, false);
                }

                rc.setLayoutX(edgeCenter.getX());
                rc.setLayoutY(edgeCenter.getY());

                // Normalise coordinates for even edge indices (0,2,4): use the neighbouring tile
                // and its opposite edge so the representation matches the server expectation and
                // the road is placed exactly where the user clicked.

                int sendX = e.x();
                int sendY = e.y();
                int sendZ = e.z();
                int sendEdgeIdx = e.edgeIdx();

                // Normalise even edge indices (0,2,4) to the neighbour tile
                if ((sendEdgeIdx & 1) == 0) { // even index → 0,2,4
                    HexGridUtil.Axial neighbourAxial = HexGridUtil.getNeighbors(
                        new HexGridUtil.Axial(e.x(), e.z())).get(sendEdgeIdx);
                    sendX = neighbourAxial.q;
                    sendZ = neighbourAxial.r;
                    sendY = -sendX - sendZ;
                    sendEdgeIdx = (sendEdgeIdx + 3) % 6; // opposite edge on neighbour (odd)
                }

                int sendSide = HexGridUtil.edgeIndexToApiSide(sendEdgeIdx);

                rc.setUserData(new int[]{sendX, sendY, sendZ, sendSide});

            }

            // Dev-Label (optional, always)
            if (de.uniks.stp25.settletp.Constants.DEV_MODE) {
                Point2D tileCenterTmp = HexGridUtil.axialToPixel(
                    new HexGridUtil.Axial(e.x(), e.z()), hexSize);
                tileCenterTmp = new Point2D(tileCenterTmp.getX() + offsetX,
                    tileCenterTmp.getY() + offsetY);
                Point2D edgeCenterTmp = HexGridUtil.roadCenter(tileCenterTmp, hexSize, e.edgeIdx(),
                    roadWidth);

                javafx.scene.text.Text lbl = new javafx.scene.text.Text(
                    String.format("(%d,%d,%d) s%d", e.x(), e.y(), e.z(), e.apiSide()));
                lbl.getProperties().put("devLabel", Boolean.TRUE);
                lbl.setMouseTransparent(true);
                lbl.setStyle("-fx-font-size: 12px; -fx-fill: yellow;");
                lbl.applyCss();
                double lw = lbl.getLayoutBounds().getWidth();
                double lh = lbl.getLayoutBounds().getHeight();
                lbl.setLayoutX(edgeCenterTmp.getX() - lw / 2);
                lbl.setLayoutY(edgeCenterTmp.getY() - lh / 2);
                boardPane.getChildren().add(lbl);
            }
        }

        // remove edge nodes no longer present (e.g., window resized smaller before tiles appear)
        c.edgeNodes.keySet().removeIf(k -> {
            if (!usedEdgeKeys.contains(k)) {
                boardPane.getChildren().remove(c.edgeNodes.get(k));
                return true;
            }
            return false;
        });

        /* --------------------------------------------------------------------
         * Cleanup: remove any RoadComponent instances that are NOT managed by
         * this renderer's edgeNodes map. These can originate from the legacy
         * BoardRenderer which is used while a road-preview is active. Once the
         * preview ends we switch back to the optimised renderer – without this
         * cleanup the previously created preview (or optimistic) road nodes
         * would remain in the scene graph and thus appear as duplicates.
         * ------------------------------------------------------------------ */
        boardPane.getChildren().removeIf(node ->
            node instanceof RoadComponent rc && !c.edgeNodes.containsValue(rc)
        );

        // kein Fallback nötig – jede Straße wurde bereits exakt einmal verarbeitet

        /* ----------------------------- buildings (vertex) ----------------------- */
        Set<String> usedVertexKeys = new HashSet<>();

        BuildingRenderer.renderBuildings(
            boardPane,
            buildings,
            ownerColors,
            buildingProvider,
            c.vertexNodes,
            usedVertexKeys,
            hexSize,
            offsetX,
            offsetY,
            hexSizeChanged);

        /* ---- vertex hitboxes (empty) ---- */
        // helper holder for unique vertex information
        class VertexInfo {

            final double x, y;
            final int tx, ty, tz, cornerIdx;

            VertexInfo(double x, double y, int tx, int ty, int tz, int ci) {
                this.x = x;
                this.y = y;
                this.tx = tx;
                this.ty = ty;
                this.tz = tz;
                this.cornerIdx = ci;
            }
        }

        // quick lookup to decide whether a neighbour tile actually exists on the current board –
        // this is required for edge/corner positions at the outer rim. When two adjacent tiles
        // would share a vertex but only one of them is part of the loaded map we must take the
        // existing one so that the server receives valid coordinates.
        java.util.Set<String> existingTiles = new java.util.HashSet<>();
        for (Pos p : positions) {
            existingTiles.add(p.tile.x() + "," + p.tile.y() + "," + p.tile.z());
        }

        Map<String, VertexInfo> vertexInfos = new HashMap<>();
        // collect unique vertices (using pixel key for dedup)
        for (Pos p : positions) {
            Point2D center = new Point2D(p.cx + offsetX, p.cy + offsetY);
            Point2D[] corners = HexGridUtil.getHexCorners(center, hexSize);
            int baseTy = -p.tile.x() - p.tile.z();

            for (int ci = 0; ci < 6; ci++) {
                Point2D corner = corners[ci];
                String pixKey = Math.round(corner.getX()) + "_" + Math.round(corner.getY());

                if (vertexInfos.containsKey(pixKey)) {
                    continue;
                }

                int targetCornerIdx;
                int tx, ty, tz;

                if (ci == 0 || ci == 3) {
                    targetCornerIdx = ci;
                    tx = p.tile.x();
                    ty = baseTy;
                    tz = p.tile.z();
                } else {
                    // map to neighbour so corner idx is 0 (top) or 3 (bottom)
                    int dir;
                    if (ci == 1) {
                        dir = 5;
                        targetCornerIdx = 3;
                    } // SE, bottom
                    else if (ci == 2) {
                        dir = 1;
                        targetCornerIdx = 0;
                    } // NE, top
                    else if (ci == 4) {
                        dir = 2;
                        targetCornerIdx = 0;
                    } // NW, top
                    else { /* ci == 5 */
                        dir = 4;
                        targetCornerIdx = 3;
                    } // SW, bottom


                    HexGridUtil.Axial axial = new HexGridUtil.Axial(p.tile.x(), p.tile.z());
                    HexGridUtil.Axial neighbour = HexGridUtil.getNeighbors(axial).get(dir);

                    int candTx = neighbour.q;
                    int candTz = neighbour.r;
                    int candTy = -candTx - candTz;

                    // Prefer neighbour tile only if it actually exists; otherwise stick to the
                    // current tile so the coordinate triple always references a valid hex.
                    if (existingTiles.contains(candTx + "," + candTy + "," + candTz)) {
                        tx = candTx;
                        tz = candTz;
                        ty = candTy;
                        targetCornerIdx = (ci == 1 || ci == 4) ? 3 : 0; // keep original mapping
                    } else {
                        // stay with current tile and normalise corner index to 0 (top) or 3
                        // (bottom) so that the resulting API side is either 6 or 0 respectively.
                        tx = p.tile.x();
                        ty = baseTy;
                        tz = p.tile.z();

                        if (ci == 1 || ci == 2) {
                            targetCornerIdx = 0; // upper half → use top corner
                        } else { /* ci == 4 || ci == 5 */
                            targetCornerIdx = 3; // lower half → use bottom corner
                        }
                    }
                }

                // Re-calculate pixel position for the finally chosen (tx,tz,targetCornerIdx)
                Point2D finalCornerPix;
                if (tx == p.tile.x() && tz == p.tile.z() && targetCornerIdx == ci) {
                    // unchanged – we already have correct pixel position
                    finalCornerPix = corner;
                } else {
                    Point2D tileCenter2 = HexGridUtil.axialToPixel(new Axial(tx, tz), hexSize);
                    Point2D[] corners2 = HexGridUtil.getHexCorners(tileCenter2, hexSize);
                    finalCornerPix = corners2[targetCornerIdx % 6];
                }

                String pixKeyFinal = Math.round(finalCornerPix.getX()) + "_" +
                    Math.round(finalCornerPix.getY());

                vertexInfos.put(pixKeyFinal,
                    new VertexInfo(finalCornerPix.getX(), finalCornerPix.getY(), tx, ty, tz,
                        targetCornerIdx));
            }
        }

        double buildingBase = hexSize * 0.28;
        for (VertexInfo v : vertexInfos.values()) {
            int apiSide = HexGridUtil.cornerIndexToApiSide(v.cornerIdx);
            String key = "v_" + v.tx + "_" + v.ty + "_" + v.tz + "_" + apiSide;
            usedVertexKeys.add(key);

            BuildingComponent bc = c.vertexNodes.get(key);
            // if component exists and already represents a settlement/city, leave it untouched
            if (bc != null && bc.getBuildingType() != BuildingType.NONE) {
                continue;
            }

            boolean created = false;
            if (bc == null) {
                bc = buildingProvider.get();
                boardPane.getChildren().add(bc);
                c.vertexNodes.put(key, bc);
                created = true;
            }

            if (created || hexSizeChanged) {
                bc.configureAsHitbox(buildingBase, false);
                bc.setUserData(new int[]{v.tx, v.ty, v.tz, v.cornerIdx});
            }

            bc.setLayoutX(v.x);
            bc.setLayoutY(v.y);

            // DEV label for vertices (settlements / cities)
            if (de.uniks.stp25.settletp.Constants.DEV_MODE) {
                int apiSideDbg = HexGridUtil.cornerIndexToApiSide(v.cornerIdx);
                javafx.scene.text.Text lbl = new javafx.scene.text.Text(
                    String.format("V(%d,%d,%d) s%d", v.tx, v.ty, v.tz, apiSideDbg));
                lbl.getProperties().put("devLabel", Boolean.TRUE);
                lbl.setMouseTransparent(true);
                lbl.setStyle("-fx-font-size: 10px; -fx-fill: cyan;");
                lbl.applyCss();
                double lw = lbl.getLayoutBounds().getWidth();
                double lh = lbl.getLayoutBounds().getHeight();
                lbl.setLayoutX(v.x - lw / 2);
                lbl.setLayoutY(v.y - lh / 2);
                boardPane.getChildren().add(lbl);
            }
        }

        // cleanup removed vertices
        c.vertexNodes.keySet().removeIf(k -> {
            if (!usedVertexKeys.contains(k)) {
                boardPane.getChildren().remove(c.vertexNodes.get(k));
                return true;
            }
            return false;
        });

        c.lastHexSize = hexSize;

        log.debug("Render", "Optimised render complete: tiles={} edges={} vertices={}",
            c.tileNodes.size(), c.edgeNodes.size(), c.vertexNodes.size());
    }

    /* ----------------------------- helper ------------------------------------ */
    private static String keyTile(Tile t) {
        return "t_" + t.x() + "_" + t.y() + "_" + t.z();
    }

    private static String edgeKey(int x, int y, int z, int side) {
        return "e_" + x + "_" + y + "_" + z + "_" + side;
    }

    /**
     * Returns a canonical key for a road that is unique irrespective of which of the two adjacent
     * tiles (and therefore which cube coordinate) is used to reference it.  The implementation
     * simply concatenates the lexicographically smaller then larger cube coordinate triple so both
     * directions yield the same key.
     */
    private static String canonicalRoadKey(int x, int y, int z, int side) {
        // Determine neighbour tile that shares this road so we can sort the coordinate pair
        int edgeIdx = HexGridUtil.apiSideToEdgeIndex(side);
        if (edgeIdx < 0) {
            // Fallback: use unique key identical to edgeKey
            return edgeKey(x, y, z, side);
        }
        HexGridUtil.Axial axial = new HexGridUtil.Axial(x, z);
        HexGridUtil.Axial neighbour = HexGridUtil.getNeighbors(axial).get(edgeIdx);
        int nx = neighbour.q;
        int nz = neighbour.r;
        int ny = -nx - nz;

        // normalise ordering
        String a = x + "," + y + "," + z;
        String b = nx + "," + ny + "," + nz;
        if (a.compareTo(b) > 0) {
            String tmp = a;
            a = b;
            b = tmp;
        }
        // side value is intentionally omitted so that both representations of the same physical
        // road (each hex reporting its own edge) map to ONE canonical key and are therefore
        // rendered exactly once.
        return a + "|" + b;
    }

    private static Map<String, Color> ownerColor(List<Player> players) {
        Map<String, Color> map = new HashMap<>();
        if (players == null) {
            return map;
        }
        for (Player p : players) {
            if (p == null) {
                continue;
            }
            String c = p.color();
            if (c == null || c.isBlank()) {
                c = "red";
            }
            try {
                map.put(p.userId(), Color.web(c));
            } catch (IllegalArgumentException ex) {
                map.put(p.userId(), Color.RED);
            }
        }
        return map;
    }

    private static String findOwner(List<Building> buildings, String edgeKey) {
        if (buildings == null) {
            return null;
        }
        for (Building b : buildings) {
            if (b.type() == BuildingEnum.ROAD) {
                if (canonicalRoadKey(b.x(), b.y(), b.z(), b.side()).equals(edgeKey)) {
                    return b.owner();
                }
            }
        }
        return null;
    }

    // vertexKey and buildingCornerPos now provided by BuildingRenderer
}
