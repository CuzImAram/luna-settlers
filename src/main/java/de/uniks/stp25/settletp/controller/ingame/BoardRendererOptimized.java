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
     * Public API (same parameters as original renderer, but without preview-specific args)
     * ---------------------------------------------------------------- */

    /**
     * Convenience overload that keeps the original public API by automatically calculating the
     * hex size from the pane dimensions.  Delegates to the new primary method that takes an
     * explicit {@code hexSize} parameter so the caller can ensure that the same size is used for
     * both geometry calculations and the visual tile components.
     */
    public static void renderBoard(
        Pane boardPane,
        List<Tile> tiles,
        List<Building> buildings,
        List<Player> players,
        Provider<HexTileComponent> tileProvider,
        Provider<BuildingComponent> buildingProvider,
        Provider<RoadComponent> roadProvider
    ) {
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
            tileProvider, buildingProvider, roadProvider,
            autoHexSize);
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

        /* ----------------------------- edge hitboxes + roads -------------------- */
        double roadLen = hexSize;
        double roadWidth = HexTileComponent.strokeWidth(hexSize);

        Map<String, Color> ownerColors = ownerColor(players);

        // quick lookup for occupied edges
        Set<String> occupiedEdgeKeys = new HashSet<>();
        if (buildings != null) {
            for (Building b : buildings) {
                if (b.type() == BuildingEnum.ROAD) {
                    occupiedEdgeKeys.add(edgeKey(b.x(), b.y(), b.z(), b.side()));
                }
            }
        }

        // iterate edges (same logic as original)
        Set<String> usedEdgeKeys = new HashSet<>();

        for (Pos p : positions) {
            Point2D center = new Point2D(p.cx + offsetX, p.cy + offsetY);
            Point2D[] corners = HexGridUtil.getHexCorners(center, hexSize);
            for (int edgeIdx = 0; edgeIdx < 6; edgeIdx++) {
                int apiSide = HexGridUtil.edgeIndexToApiSide(edgeIdx);

                int targetEdgeIdx = edgeIdx;
                int tx = p.tile.x();
                int ty = -tx - p.tile.z();
                int tz = p.tile.z();

                if (apiSide < 0) {
                    // remap to neighbour so we use opposite valid edge index (1,3,5)
                    targetEdgeIdx = (edgeIdx + 3) % 6; // opposite
                    apiSide = HexGridUtil.edgeIndexToApiSide(targetEdgeIdx);
                    if (apiSide < 0) {
                        continue; // should not happen
                    }

                    int dir = Math.floorMod(1 - edgeIdx, 6);
                    HexGridUtil.Axial axial = new HexGridUtil.Axial(p.tile.x(), p.tile.z());
                    HexGridUtil.Axial neighbour = HexGridUtil.getNeighbors(axial).get(dir);
                    tx = neighbour.q;
                    tz = neighbour.r;
                    ty = -tx - tz;
                }

                String edgeKey = edgeKey(tx, ty, tz, apiSide);
                usedEdgeKeys.add(edgeKey);

                // obtain or create component
                RoadComponent rc = c.edgeNodes.get(edgeKey);
                boolean newlyCreated = false;
                if (rc == null) {
                    rc = roadProvider.get();
                    boardPane.getChildren().add(rc); // roads below buildings, added earlier
                    c.edgeNodes.put(edgeKey, rc);
                    newlyCreated = true;
                }

                // orientation / position (re)calc if new or size changed
                boolean occupied = occupiedEdgeKeys.contains(edgeKey);
                boolean currentlyRoadVisible = rc.isRoadVisible();
                boolean needReconf = newlyCreated || hexSizeChanged || (currentlyRoadVisible != occupied);

                if (needReconf) {
                    Point2D a = corners[edgeIdx];
                    Point2D bPt = corners[(edgeIdx + 1) % 6];
                    double orientation = Math.toDegrees(
                        Math.atan2(bPt.getY() - a.getY(), bPt.getX() - a.getX()));
                    Point2D edgeCenter = HexGridUtil.getEdgeCenter(center, hexSize, edgeIdx);
                    if (edgeIdx == 3 || edgeIdx == 5) {
                        double nX = -Math.sin(Math.toRadians(orientation));
                        double nY = Math.cos(Math.toRadians(orientation));
                        double shift = roadWidth / 2.0;
                        if (edgeIdx == 3) {
                            shift = -shift;
                        }
                        edgeCenter = new Point2D(edgeCenter.getX() + nX * shift,
                            edgeCenter.getY() + nY * shift);
                    }

                    rc.setInteractHandler(null);
                    if (occupied) {
                        Color ownerCol = ownerColors.getOrDefault(findOwner(buildings, edgeKey),
                            Color.GREY);
                        log.info("Road", "Render placed road  key={}  edgeIdx={}  orientation={}", edgeKey, edgeIdx, String.format("%.1f", orientation));
                        rc.configureAsRoad(roadLen, roadWidth, orientation, ownerCol);
                    } else {
                        rc.configureAsHitbox(roadLen, roadWidth, orientation, false);
                    }
                    rc.setLayoutX(edgeCenter.getX());
                    rc.setLayoutY(edgeCenter.getY());

                    // store tile coords + side as in original renderer so controller previews work
                    rc.setUserData(new int[]{tx, ty, tz, apiSide});
                }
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

        /* ---- ensure roads for every building in list (fallback if edge-loop missed it) ---- */
        if (buildings != null) {
            for (Building b : buildings) {
                if (b.type() != BuildingEnum.ROAD) continue;
                String key = edgeKey(b.x(), b.y(), b.z(), b.side());
                RoadComponent rc = c.edgeNodes.get(key);
                if (rc == null) {
                    // This can happen if the edge lies on tile side we skipped or due to earlier
                    // key mismaps. Create fresh component so road becomes visible.
                    int edgeIdx = HexGridUtil.apiSideToEdgeIndex(b.side());
                    if (edgeIdx < 0) { continue; }
                    // find tile center
                    Point2D tileCenter = HexGridUtil.axialToPixel(new Axial(b.x(), b.z()), hexSize);
                    Point2D center = new Point2D(tileCenter.getX() + offsetX, tileCenter.getY() + offsetY);
                    Point2D[] corners = HexGridUtil.getHexCorners(center, hexSize);
                    Point2D a = corners[edgeIdx];
                    Point2D bPt = corners[(edgeIdx+1)%6];
                    double orientation = Math.toDegrees(Math.atan2(bPt.getY()-a.getY(), bPt.getX()-a.getX()));
                    Point2D edgeCenter = HexGridUtil.getEdgeCenter(center, hexSize, edgeIdx);
                    if(edgeIdx==3||edgeIdx==5){
                        double nX=-Math.sin(Math.toRadians(orientation));
                        double nY=Math.cos(Math.toRadians(orientation));
                        double shift=roadWidth/2.0;
                        if(edgeIdx==3) shift=-shift;
                        edgeCenter=new Point2D(edgeCenter.getX()+nX*shift,edgeCenter.getY()+nY*shift);
                    }
                    rc = roadProvider.get();
                    Color col = ownerColors.getOrDefault(b.owner(), Color.GREY);
                    rc.configureAsRoad(roadLen, roadWidth, orientation, col);
                    rc.setLayoutX(edgeCenter.getX());
                    rc.setLayoutY(edgeCenter.getY());
                    boardPane.getChildren().add(rc);
                    c.edgeNodes.put(key, rc);
                    rc.toBack(); // Keep placed roads below settlements
                }
            }
        }

        /* ----------------------------- buildings (vertex) ----------------------- */
        double buildingBase = hexSize * 0.28;
        Set<String> usedVertexKeys = new HashSet<>();

        /* ---- already placed settlements / cities ---- */
        if (buildings != null) {
            for (Building b : buildings) {
                if (b.type() == BuildingEnum.ROAD) {
                    continue; // handled above
                }
                int side = b.side();
                String key = vertexKey(b.x(), b.y(), b.z(), side);
                usedVertexKeys.add(key);

                BuildingComponent bc = c.vertexNodes.get(key);
                boolean created = false;
                if (bc == null) {
                    bc = buildingProvider.get();
                    boardPane.getChildren().add(bc);
                    c.vertexNodes.put(key, bc);
                    created = true;
                }

                BuildingType desiredType = (b.type() == BuildingEnum.CITY) ? BuildingType.CITY
                    : BuildingType.SETTLEMENT;
                boolean typeMismatch = bc.getBuildingType() != desiredType;

                if (created || hexSizeChanged || typeMismatch) {
                    Color col = ownerColors.getOrDefault(b.owner(), Color.GREY);
                    bc.configureAsBuilding(desiredType, buildingBase, col);
                    bc.toFront();
                    bc.setUserData(new int[]{b.x(), b.y(), b.z(), b.side()});
                }

                Point2D pos = buildingCornerPos(b, hexSize, offsetX, offsetY);
                bc.setLayoutX(pos.getX());
                bc.setLayoutY(pos.getY());
            }
        }

        /* ---- vertex hitboxes (empty) ---- */
        // helper holder for unique vertex information
        class VertexInfo {
            final double x, y; final int tx, ty, tz, cornerIdx;
            VertexInfo(double x,double y,int tx,int ty,int tz,int ci){this.x=x;this.y=y;this.tx=tx;this.ty=ty;this.tz=tz;this.cornerIdx=ci;}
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
                    if (ci == 1) { dir = 5; targetCornerIdx = 3; } // SE, bottom
                    else if (ci == 2) { dir = 1; targetCornerIdx = 0; } // NE, top
                    else if (ci == 4) { dir = 2; targetCornerIdx = 0; } // NW, top
                    else { /* ci == 5 */ dir = 4; targetCornerIdx = 3; } // SW, bottom

                    HexGridUtil.Axial axial = new HexGridUtil.Axial(p.tile.x(), p.tile.z());
                    HexGridUtil.Axial neighbour = HexGridUtil.getNeighbors(axial).get(dir);
                    tx = neighbour.q;
                    tz = neighbour.r;
                    ty = -tx - tz;
                }

                vertexInfos.put(pixKey,
                    new VertexInfo(corner.getX(), corner.getY(), tx, ty, tz, targetCornerIdx));
            }
        }

        for (VertexInfo v : vertexInfos.values()) {
            int apiSide = HexGridUtil.cornerIndexToApiSide(v.cornerIdx);
            String key = vertexKey(v.tx, v.ty, v.tz, apiSide);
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

    private static String vertexKey(Building b) {
        return vertexKey(b.x(), b.y(), b.z(), b.side());
    }

    private static String vertexKey(int x, int y, int z, int side) {
        return "v_" + x + "_" + y + "_" + z + "_" + side;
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
                if (edgeKey(b.x(), b.y(), b.z(), b.side()).equals(edgeKey)) {
                    return b.owner();
                }
            }
        }
        return null;
    }

    private static Point2D buildingCornerPos(Building b, double hexSize, double offX, double offY) {
        Point2D tileCenter = HexGridUtil.axialToPixel(new Axial(b.x(), b.z()), hexSize);
        Point2D boardCenter = new Point2D(tileCenter.getX() + offX, tileCenter.getY() + offY);
        int cornerIdx = HexGridUtil.apiSideToCornerIndex(b.side());
        return HexGridUtil.getHexCorners(boardCenter, hexSize)[cornerIdx % 6];
    }
}
