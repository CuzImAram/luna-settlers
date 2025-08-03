package de.uniks.stp25.settletp.services;

import static com.sun.javafx.application.PlatformImpl.runLater;

import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.HarborTemplate;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.TileTemplate;
import de.uniks.stp25.settletp.model.dto.CreateMapTemplateDto;
import de.uniks.stp25.settletp.model.dto.UpdateMapTemplateDto;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.services.rest.MapTemplatesService;
import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import de.uniks.stp25.settletp.util.ScreenshotUtil;
import java.util.ArrayList;
import java.util.List;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Point2D;
import javafx.scene.layout.Pane;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;

/**
 * Encapsulates the pure business logic of the map editor (tile + harbour data and mutation rules)
 * so the {@code MapEditorController} can focus on view related concerns only.
 */
public class MapEditorService {

    public static final de.uniks.stp25.settletp.util.AppLogger log = de.uniks.stp25.settletp.util.AppLogger.of(
        MapEditorService.class);
    private List<Tile> tiles = new ArrayList<>();
    private List<Harbor> harbors = new ArrayList<>();
    public Pane canvas;
    @Inject
    public BoardCanvasService canvasService;
    public final ChangeListener<Number> hexsizeChangeListener = (obs, oldVal, newVal) -> {
        double size = newVal.doubleValue();
        if (size > 0) {
            canvasService.setOffset(canvasService.getBoardCanvas().getWidth() / 2,
                canvasService.getBoardCanvas().getHeight() / 2);
            runLater(() -> canvasService.redrawCanvas(size));
        }
    };
    @Inject
    BoardGeometryService geometryService;
    public final ChangeListener<Number> windowChangeListener = (obs, oldVal, newVal) -> {
        double size = geometryService.hexSizeProperty().get();
        if (size > 0) {
            canvasService.setOffset(canvasService.getBoardCanvas().getWidth() / 2,
                canvasService.getBoardCanvas().getHeight() / 2);
            runLater(() -> canvasService.redrawCanvas(size));
        }
    };

    @Inject
    MapTemplatesService mapTemplatesService;
    @Inject
    FulibFxApp app;

    @Inject
    public MapEditorService() {
    }

    /**
     * Must be called once by the controller after construction.
     */
    public void initialize(Pane canvasBox, List<Tile> initTiles, List<Harbor> initHarbors) {
        initializeDefaultGrid();
        if (initTiles != null) {
            tiles.addAll(initTiles);
        }
        if (initHarbors != null) {
            harbors.addAll(initHarbors);
        }

        canvasService.init(canvasBox);

        // The Canvas is created with width/height 0 and receives its final size only after the
        // first JavaFX layout pass.  Setting the offset immediately would therefore use the wrong
        // values and place the board in the top-left corner.  Defer the calculation to the next
        // frame when the dimensions are available.
        javafx.application.Platform.runLater(() -> {
            if (canvasService.getBoardCanvas() != null) {
                canvasService.setOffset(canvasService.getBoardCanvas().getWidth() / 2,
                    canvasService.getBoardCanvas().getHeight() / 2);
            }
        });

        // Provide the initial data to the canvas renderer now that tiles/harbors lists are ready.
        canvasService.updateTiles(tiles);
        canvasService.updateHarbors(harbors);

        // add multiple listeners for re-rendering
        app.stage().getScene().widthProperty().addListener(this.windowChangeListener);
        app.stage().getScene().heightProperty().addListener(this.windowChangeListener);
        geometryService.hexSizeProperty().addListener(this.hexsizeChangeListener);

        // Store reference for potential external use.
        this.canvas = canvasBox;
    }

    public void handleCanvasClick(double canvasX, double canvasY, Mode mode, TileType selectedType,
        int numberToken) {

        double centreX = canvasService.getBoardCanvas().getWidth() / 2.0;
        double centreY = canvasService.getBoardCanvas().getHeight() / 2.0;
        Point2D local = new Point2D(canvasX - centreX, canvasY - centreY);

        double size = geometryService.hexSizeProperty().get();
        Axial axial = HexCoordUtil.pixelToAxial(local, size);

        Tile existing = tiles.stream().filter(t -> t.x() == axial.q() && t.z() == axial.r())
            .findFirst().orElse(null);

        if (existing == null) {
            return; // outside prepared grid
        }

        switch (mode) {
            case PLACE -> {
                boolean harborOnDisplayedTile = harbors.stream().anyMatch(h -> {
                    // Harbor is visually rendered on the neighbour that Harbor.toAxial() returns
                    Axial a = h.toAxial();
                    return a.q() == existing.x() && a.r() == existing.z();
                });

                if (!harborOnDisplayedTile && existing.type() == TileType.SPACER) {
                    int token = selectedType == TileType.DESERT ? 7 : numberToken;
                    replaceTile(
                        new Tile(existing.x(), existing.y(), existing.z(), selectedType, token));
                    log.info("MapEditorService",
                        String.format("Placed tile %s at (%d,%d,%d) with token %d",
                            selectedType.name(), existing.x(), existing.y(), existing.z(),
                            numberToken));
                }
            }
            case REMOVE -> {
                // Determine if the clicked display tile currently shows a harbor icon. In that
                // case we want to remove ONLY the harbor but keep the underlying land tile.

                boolean harborDisplayedOnTile = harbors.stream().anyMatch(h -> {
                    Axial display = h.toAxial();
                    return display.q() == existing.x() && display.r() == existing.z();
                });

                if (harborDisplayedOnTile) {
                    // Remove all harbors rendered on this display tile (there can only be one but
                    // use removeIf for completeness). Do NOT touch the tile itself.
                    harbors.removeIf(h -> {
                        Axial display = h.toAxial();
                        return display.q() == existing.x() && display.r() == existing.z();
                    });
                } else {
                    // Regular tile removal logic
                    if (existing.type() != TileType.SPACER) {
                        replaceTile(
                            new Tile(existing.x(), existing.y(), existing.z(), TileType.SPACER, 0));
                    }
                    // Remove possible harbor anchored on the centre tile (rare but keep previous
                    // behaviour)
                    harbors.removeIf(h -> h.x() == existing.x() && h.y() == existing.y()
                        && h.z() == existing.z());
                }
            }
            case HARBOR -> processHarbor(existing);
        }

        deduplicateSpacers();
        canvasService.updateTiles(tiles);
        canvasService.updateHarbors(harbors);
        canvasService.redrawCanvas(size);
    }

    /* ------------------------------------------------- public harbour API ------------- */

    public Harbor findHarborByDisplayTile(int displayQ, int displayR) {
        return harbors.stream().filter(h -> {
            Axial a = h.toAxial();
            return a.q() == displayQ && a.r() == displayR;
        }).findFirst().orElse(null);
    }

    public void setHarborResource(Harbor harbor, Resources res) {
        if (harbor == null) {
            return;
        }
        log.info("MapEditorService",
            String.format("Set harbor (%d,%d,%d) resource to %s", harbor.x(), harbor.y(),
                harbor.z(), res));
        harbors.remove(harbor);
        harbors.add(new Harbor(harbor.x(), harbor.y(), harbor.z(), res, harbor.side()));
        double size = geometryService.hexSizeProperty().get();
        canvasService.updateHarbors(harbors);
        canvasService.redrawCanvas(size);
    }

    /* ------------------------------------------------- helper methods ----------------- */

    private void processHarbor(Tile centreTile) {
        int q = centreTile.x();
        int y = centreTile.y();
        int r = centreTile.z();

        Harbor harbor = harbors.stream().filter(h -> h.x() == q && h.y() == y && h.z() == r)
            .findFirst().orElse(null);

        if (harbor == null) {
            // Create a new harbor only on land tiles (not Spacer or Desert) that are adjacent to at
            // least one sea (Spacer) tile.
            if (centreTile.type() != TileType.SPACER && centreTile.type() != TileType.DESERT
                && hasSpacerNeighbour(q, r)) {
                int side = findFirstAvailableSide(q, r);
                if (side != -1) {
                    harbors.add(new Harbor(q, y, r, null, side));
                    log.info("MapEditorService",
                        String.format("Placed harbor at (%d,%d,%d) with side %d", q, y, r, side));
                }
            }
        } else {
            // Rotate harbor but only onto sides that are adjacent to Spacer tiles.
            int[] sides = {1, 3, 5, 7, 9, 11};
            int idx = java.util.Arrays.binarySearch(sides, harbor.side());
            if (idx < 0) {
                idx = 0;
            }

            int newSide = harbor.side();
            for (int i = 1; i <= sides.length; i++) {
                int candidate = sides[(idx + i) % sides.length];
                if (isSideValid(q, r, candidate) && isDisplayTileNotOccupied(q, r, candidate,
                    harbor)) {
                    newSide = candidate;
                    break;
                }
            }

            harbors.remove(harbor);
            harbors.add(new Harbor(q, y, r, harbor.type(), newSide));
        }
    }

    /* ------------------------------------------------- internal helpers -------------- */

    /**
     * Replaces any existing tile at the same axial cube coordinates with the given tile. This
     * guarantees that at most one tile exists per board position and therefore prevents the
     * creation of duplicate entries that previously caused the "double click to remove" issue in
     * the editor.
     */
    private void replaceTile(Tile tile) {
        tiles.removeIf(t -> t.x() == tile.x() && t.z() == tile.z());
        tiles.add(tile);
    }

    /**
     * Removes duplicate spacer tiles that may have been introduced by earlier bugs. A spacer is
     * considered duplicate if more than one spacer is stored for the same axial coordinates. The
     * method keeps exactly one entry (the last encountered) per coordinate.
     */
    private void deduplicateSpacers() {
        java.util.Map<String, Tile> unique = new java.util.HashMap<>();
        for (Tile t : tiles) {
            String key = t.x() + "|" + t.z();
            // Always override – the last value wins so the final board state corresponds to the
            // most recently placed tile for the coordinate.
            unique.put(key, t);
        }
        tiles.clear();
        tiles.addAll(unique.values());
    }

    private boolean hasSpacerNeighbour(int q, int r) {
        int[][] dirs = {{1, 0}, {1, -1}, {0, -1}, {-1, 0}, {-1, 1}, {0, 1}};
        for (int[] d : dirs) {
            int nq = q + d[0];
            int nr = r + d[1];
            for (Tile t : tiles) {
                if (t.x() == nq && t.z() == nr && t.type() == TileType.SPACER) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Checks whether the neighbour that corresponds to the given side is a Spacer tile.
     */
    private boolean isSideValid(int q, int r, int side) {
        // Use the same direction mapping that Harbor.toAxial() uses.
        int nq = q;
        int nr = r;
        switch (side) {
            case 1 -> {
                nq = q + 1;
                nr = r - 1;
            }
            case 3 -> nq = q + 1;
            case 5 -> nr = r + 1;
            case 7 -> {
                nq = q - 1;
                nr = r + 1;
            }
            case 9 -> nq = q - 1;
            case 11 -> nr = r - 1;
            default -> {
                return false;
            }
        }
        for (Tile t : tiles) {
            if (t.x() == nq && t.z() == nr) {
                return t.type() == TileType.SPACER;
            }
        }
        return false;
    }

    /**
     * Like findFirstValidSide but also ensures that the display tile is not already occupied by
     * another harbour (optionally ignoring a given harbour e.g. during rotation).
     */
    private int findFirstAvailableSide(int q, int r) {
        int[] sides = {1, 3, 5, 7, 9, 11};
        int idx = java.util.Arrays.binarySearch(sides, 1);
        if (idx < 0) {
            idx = 0;
        }
        for (int i = 0; i < sides.length; i++) {
            int candidate = sides[(idx + i) % sides.length];
            if (isSideValid(q, r, candidate) && isDisplayTileNotOccupied(q, r, candidate, null)) {
                return candidate;
            }
        }
        return -1;
    }

    private boolean isDisplayTileNotOccupied(int q, int r, int side, Harbor ignore) {
        // Determine where the harbour would be displayed
        int dq = 0, dr = 0;
        switch (side) {
            case 1 -> {
                dq = 1;
                dr = -1;
            }
            case 3 -> dq = 1;
            case 5 -> dr = 1;
            case 7 -> {
                dq = -1;
                dr = 1;
            }
            case 9 -> dq = -1;
            case 11 -> dr = -1;
            default -> {
            }
        }
        int targetQ = q + dq;
        int targetR = r + dr;
        return harbors.stream().filter(h -> h != ignore).noneMatch(h -> {
            Axial a = h.toAxial();
            return a.q() == targetQ && a.r() == targetR;
        });
    }

    private void initializeDefaultGrid() {
        tiles.clear();
        harbors.clear();
        for (int q = -4; q <= 4; q++) {
            int r1 = Math.max(-4, -q - 4);
            int r2 = Math.min(4, -q + 4);
            for (int r = r1; r <= r2; r++) {
                int y = -q - r;
                tiles.add(new Tile(q, y, r, TileType.SPACER, 0));
            }
        }
    }

    public void saveMap(String name, String id) {
        ScreenshotUtil screenshotUtil = new ScreenshotUtil();
        String base64Screenshot = screenshotUtil.captureAppBase64(app, canvas);

        List<HarborTemplate> harborsTemplate = new ArrayList<>();
        List<TileTemplate> tileTemplates = new ArrayList<>();

        String mapName;
        if (name == null || name.trim().isEmpty()) {
            mapName = "Untitled Map";
        } else {
            mapName = name.trim();
            if (mapName.length() > 16) {
                mapName = mapName.substring(0, 16);
            }
        }
        for (Tile t : tiles) {
            if (t.type().equals(TileType.SPACER)) {
                continue;
            }
            String tokenStr = t.numberToken() != 0 ? String.valueOf(t.numberToken()) : "random";
            tileTemplates.add(new TileTemplate(t.x(), t.y(), t.z(), t.type(), tokenStr));
        }

        for (Harbor h : harbors) {
            harborsTemplate.add(new HarborTemplate(h.x(), h.y(), h.z(), h.side(), h.type()));
        }

        UpdateMapTemplateDto dto = new UpdateMapTemplateDto(mapName, base64Screenshot,
            "No Description", tileTemplates, harborsTemplate);

        this.mapTemplatesService.updateMapTemplate(id, dto).blockingSubscribe(
            response -> log.info("MapEditorService", "Map saved successfully: " + response),
            error -> log.error("MapEditorService", "Error saving map: " + error.getMessage()));
    }

    public void saveMapAsCopy(String name) {
        ScreenshotUtil screenshotUtil = new ScreenshotUtil();
        String base64Screenshot = screenshotUtil.captureAppBase64(app, canvas);

        List<TileTemplate> tileTemplates = new ArrayList<>();
        List<HarborTemplate> harborsTemplate = new ArrayList<>();

        String mapName;
        if (name == null || name.trim().isEmpty()) {
            mapName = "Untitled Map";
        } else {
            mapName = name.trim();
            if (mapName.length() > 16) {
                mapName = mapName.substring(0, 16);
            }
        }

        for (Tile t : tiles) {
            if (t.type().equals(TileType.SPACER)) {
                continue;
            }
            String tokenStr2 = t.numberToken() == 0 ? "random" : String.valueOf(t.numberToken());
            tileTemplates.add(new TileTemplate(t.x(), t.y(), t.z(), t.type(), tokenStr2));
        }

        for (Harbor h : harbors) {
            harborsTemplate.add(new HarborTemplate(h.x(), h.y(), h.z(), h.side(), h.type()));
        }
        CreateMapTemplateDto dto = new CreateMapTemplateDto(mapName, base64Screenshot,
            "No Description", tileTemplates, harborsTemplate);

        this.mapTemplatesService.createMapTemplate(dto).blockingSubscribe(
            response -> log.info("MapEditorService", "Map saved successfully: " + response),
            error -> log.error("MapEditorService",
                "Error saving map as copy: " + error.getMessage()));
    }

    public enum Mode {PLACE, REMOVE, HARBOR}

    public void destroy() {
        app.stage().getScene().widthProperty().removeListener(this.windowChangeListener);
        app.stage().getScene().heightProperty().removeListener(this.windowChangeListener);
        geometryService.hexSizeProperty().removeListener(this.hexsizeChangeListener);

        // Reset the hex size so that reopening the editor fires a change event again. Otherwise
        // the property keeps its previous value and no listener is triggered, leading to a missing
        // offset update and the board being rendered at the origin (top-left corner).
        geometryService.hexSizeProperty().set(0);
        tiles = new ArrayList<>();
        harbors = new ArrayList<>();
        canvasService.destroy();
    }

}
