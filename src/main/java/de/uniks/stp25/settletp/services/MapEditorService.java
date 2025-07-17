package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.util.HexGridUtil;
import de.uniks.stp25.settletp.services.BoardCanvasService;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javafx.application.Platform;
import javafx.geometry.Point2D;
import javafx.scene.layout.Pane;

/**
 * Encapsulates the pure business logic of the map editor (tile + harbour data and mutation rules)
 * so the {@code MapEditorController} can focus on view related concerns only.
 */
public class MapEditorService {

    public enum Mode { PLACE, REMOVE, HARBOR }

    private final List<Tile> tiles = new ArrayList<>();
    private final List<Harbor> harbors = new ArrayList<>();

    @Inject
    BoardGeometryService geometryService;

    @Inject
    public BoardCanvasService canvasService;

    /**
     * Must be called once by the controller after construction.
     */
    public void initialize(Pane canvasBox) {
        initializeDefaultGrid(4);
        canvasService.init(canvasBox, tiles, harbors);

        double hexSize = geometryService.hexSizeProperty().get();
        Platform.runLater(() -> canvasService.redrawCanvas(hexSize));
    }

    public void handleCanvasClick(double canvasX, double canvasY, Mode mode,
                                  TileType selectedType, int numberToken) {

        double centreX = canvasService.getBoardCanvas().getWidth() / 2.0;
        double centreY = canvasService.getBoardCanvas().getHeight() / 2.0;
        Point2D local = new Point2D(canvasX - centreX, canvasY - centreY);

        double size = geometryService.hexSizeProperty().get();
        HexGridUtil.Axial axial = HexGridUtil.pixelToAxial(local, size);

        Tile existing = tiles.stream()
            .filter(t -> t.x() == axial.q() && t.z() == axial.r())
            .findFirst()
            .orElse(null);

        if (existing == null) {
            return; // outside prepared grid
        }

        switch (mode) {
            case PLACE -> {
                if (existing.type() == TileType.SPACER) {
                    tiles.remove(existing);
                    tiles.add(new Tile(existing.x(), existing.y(), existing.z(), selectedType,
                        numberToken));
                }
            }
            case REMOVE -> {
                if (existing.type() != TileType.SPACER) {
                    tiles.remove(existing);
                    tiles.add(new Tile(existing.x(), existing.y(), existing.z(), TileType.SPACER, 0));
                }
                harbors.removeIf(h -> h.x() == existing.x() && h.y() == existing.y() && h.z() == existing.z());
            }
            case HARBOR -> processHarbor(existing);
        }

        canvasService.updateTiles(tiles);
        canvasService.updateHarbors(harbors);
        canvasService.redrawCanvas(size);
    }

    /* ------------------------------------------------- helper methods ----------------- */

    private void processHarbor(Tile centreTile) {
        int q = centreTile.x();
        int y = centreTile.y();
        int r = centreTile.z();

        Harbor harbor = harbors.stream()
            .filter(h -> h.x() == q && h.y() == y && h.z() == r)
            .findFirst()
            .orElse(null);

        if (harbor == null) {
            if (centreTile.type() != TileType.SPACER && centreTile.type() != TileType.DESERT &&
                hasNonSpacerNeighbour(q, r)) {
                harbors.add(new Harbor(q, y, r, null, 1));
            }
        } else {
            int[] sides = {1, 3, 5, 7, 9, 11};
            int idx = java.util.Arrays.binarySearch(sides, harbor.side());
            if (idx < 0) idx = 0;
            int newSide = sides[(idx + 1) % sides.length];
            harbors.remove(harbor);
            harbors.add(new Harbor(q, y, r, harbor.type(), newSide));
        }
    }

    private boolean hasNonSpacerNeighbour(int q, int r) {
        int[][] dirs = {{1, 0}, {1, -1}, {0, -1}, {-1, 0}, {-1, 1}, {0, 1}};
        for (int[] d : dirs) {
            int nq = q + d[0];
            int nr = r + d[1];
            for (Tile t : tiles) {
                if (t.x() == nq && t.z() == nr && t.type() != TileType.SPACER) {
                    return true;
                }
            }
        }
        return false;
    }

    private void initializeDefaultGrid(int radius) {
        tiles.clear();
        harbors.clear();
        for (int q = -radius; q <= radius; q++) {
            int r1 = Math.max(-radius, -q - radius);
            int r2 = Math.min(radius, -q + radius);
            for (int r = r1; r <= r2; r++) {
                int y = -q - r;
                tiles.add(new Tile(q, y, r, TileType.SPACER, 0));
            }
        }
    }
    @Inject
    public MapEditorService() {
    }
}
