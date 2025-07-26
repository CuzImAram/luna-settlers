package de.uniks.stp25.settletp.model.cache;

import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.Map;
import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import de.uniks.stp25.settletp.util.HexTopologyUtil;
import de.uniks.stp25.settletp.util.HexTopologyUtil.RoadKey;
import de.uniks.stp25.settletp.util.HexTopologyUtil.VertexKey;
import javafx.application.Platform;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Manages board topology, map data, and robber position.
 */
@Singleton
public class GameBoardCache {

    private static final AppLogger logger = AppLogger.of(GameBoardCache.class);

    // Map and board data
    private final ObjectProperty<Map> map = new SimpleObjectProperty<>();
    private final ObservableList<Tile> tiles = FXCollections.observableArrayList();
    private final ObservableList<Harbor> harbors = FXCollections.observableArrayList();

    // Board topology
    private final ObservableList<VertexKey> vertexPositions = FXCollections.observableArrayList();
    private final ObservableList<RoadKey> roadPositions = FXCollections.observableArrayList();
    private final BooleanProperty boardReady = new SimpleBooleanProperty(false);

    // Robber information
    private Point3D lastRob;
    private Runnable robberDrawCallback;

    @Inject
    public GameBoardCache() {
    }

    /**
     * Updates the map and triggers board topology computation.
     */
    public void updateMap(Map newMap) {
        this.map.set(newMap);
        if (newMap != null) {
            this.tiles.setAll(newMap.tiles());
            this.harbors.setAll(newMap.harbors());
            computeBoardTopology();
            logger.info("BOARD", "Updated map with {} tiles and {} harbors",
                newMap.tiles().size(), newMap.harbors().size());
        }
    }

    /**
     * Rebuilds vertex and road positions from the current map.
     */
    public void computeBoardTopology() {
        if (this.map.get() == null || this.map.get().tiles() == null) {
            return;
        }

        Set<String> uniqueVertexKeys = new HashSet<>();
        Set<String> uniqueRoadKeys = new HashSet<>();
        List<VertexKey> newVertices = new ArrayList<>();
        List<RoadKey> newRoads = new ArrayList<>();

        for (Tile t : this.map.get().tiles()) {
            int q = t.x();
            int r = t.z();

            // Add vertices
            for (VertexKey vk : HexTopologyUtil.enumerateAdjacentVertices(q, r)) {
                String key = vk.x() + "," + vk.y() + "," + vk.z() + "|" + vk.side();
                if (uniqueVertexKeys.add(key)) {
                    newVertices.add(vk);
                }
            }

            // Add roads
            for (RoadKey rk : HexTopologyUtil.enumerateAdjacentRoads(q, r)) {
                String canonKey = canonicalRoadKey(rk);
                if (uniqueRoadKeys.add(canonKey)) {
                    newRoads.add(rk);
                }
            }
        }

        vertexPositions.setAll(newVertices);
        roadPositions.setAll(newRoads);
        boardReady.set(!vertexPositions.isEmpty() && !roadPositions.isEmpty());

        logger.info("BOARD", "Computed board topology: {} vertices, {} roads",
            newVertices.size(), newRoads.size());
    }

    /**
     * Updates the robber position and triggers callback if set.
     */
    public void setLastRob(Point3D lastRob) {
        logger.debug("BOARD", "Robber moved to: {}", lastRob);
        this.lastRob = lastRob;
        if (robberDrawCallback != null) {
            Platform.runLater(robberDrawCallback);
        }
    }

    /**
     * Returns a canonical identifier for a road that is identical irrespective of which
     * adjacent tile is used to specify it.
     */
    private static String canonicalRoadKey(RoadKey rk) {
        if (rk == null) {
            return "";
        }

        int edgeIdx = HexTopologyUtil.apiSideToEdgeIndex(rk.side());
        if (edgeIdx < 0) {
            return rk.x() + "," + rk.y() + "," + rk.z() + "|" + rk.side();
        }

        Axial axial = new Axial(rk.x(), rk.z());
        Axial neighbour = HexCoordUtil.getNeighbors(axial).get(edgeIdx);

        int nx = neighbour.q();
        int nz = neighbour.r();
        int ny = -nx - nz;

        int cmp = HexTopologyUtil.compareCubeCoords(
            rk.x(), rk.y(), rk.z(), nx, ny, nz);

        int ax, ay, az, bx, by, bz;
        if (cmp <= 0) {
            ax = rk.x();
            ay = rk.y();
            az = rk.z();
            bx = nx;
            by = ny;
            bz = nz;
        } else {
            ax = nx;
            ay = ny;
            az = nz;
            bx = rk.x();
            by = rk.y();
            bz = rk.z();
        }

        return ax + "," + ay + "," + az + "|" + bx + "," + by + "," + bz;
    }

    /**
     * Returns a canonical identifier for a building road.
     */
    public static String canonicalRoadKey(de.uniks.stp25.settletp.model.Building b) {
        if (b == null) {
            return "";
        }

        String format = String.format("%d,%d,%d|%d", b.x(), b.y(), b.z(), b.side());
        if (b.type() != BuildingEnum.ROAD) {
            return format;
        }

        int edgeIdx = HexTopologyUtil.apiSideToEdgeIndex(b.side());
        if (edgeIdx < 0) {
            return format;
        }

        Axial axial = new Axial(b.x(), b.z());
        Axial neighbour = HexCoordUtil.getNeighbors(axial).get(edgeIdx);

        int nx = neighbour.q();
        int nz = neighbour.r();
        int ny = -nx - nz;

        int cmp = HexTopologyUtil.compareCubeCoords(
            b.x(), b.y(), b.z(), nx, ny, nz);

        int ax, ay, az, bx, by, bz;
        if (cmp <= 0) {
            ax = b.x();
            ay = b.y();
            az = b.z();
            bx = nx;
            by = ny;
            bz = nz;
        } else {
            ax = nx;
            ay = ny;
            az = nz;
            bx = b.x();
            by = b.y();
            bz = b.z();
        }

        return ax + "," + ay + "," + az + "|" + bx + "," + by + "," + bz;
    }

    /**
     * Clears all board data and resets readiness flag.
     */
    public void clean() {
        map.set(null);
        tiles.clear();
        harbors.clear();
        vertexPositions.clear();
        roadPositions.clear();
        boardReady.set(false);
        lastRob = null;
        robberDrawCallback = null;

        logger.debug("BOARD", "Cleaned board cache");
    }

    // Getters and property accessors
    public ObjectProperty<Map> getMap() {
        return map;
    }

    public ObservableList<Tile> getTiles() {
        return tiles;
    }

    public ObservableList<Harbor> getHarbors() {
        return harbors;
    }

    public ObservableList<VertexKey> getVertexPositions() {
        return FXCollections.unmodifiableObservableList(vertexPositions);
    }

    public ObservableList<RoadKey> getRoadPositions() {
        return FXCollections.unmodifiableObservableList(roadPositions);
    }

    public javafx.beans.property.ReadOnlyBooleanProperty boardReadyProperty() {
        return boardReady;
    }

    public boolean isBoardReady() {
        return boardReady.get();
    }

    public Point3D getLastRob() {
        return lastRob;
    }

    public void setRobberDrawCallback(Runnable callback) {
        this.robberDrawCallback = callback;
    }
}
