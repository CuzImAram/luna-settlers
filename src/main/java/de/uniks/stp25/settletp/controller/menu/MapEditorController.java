package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.services.BoardCanvasService;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.List;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.event.OnRender;

@Controller
public class MapEditorController extends SimpleController {

    @FXML
    public StackPane pane;
    @FXML
    public VBox canvasBox;
    @FXML
    public VBox buttonsBox;
    @FXML
    public Button saveButton;

    // tile selector buttons injected from FXML
    @FXML
    public Button foodTileButton;
    @FXML
    public Button biofiberTileButton;
    @FXML
    public Button carbonfiberTileButton;
    @FXML
    public Button alloysTileButton;
    @FXML
    public Button heliumTileButton;
    @FXML
    public Button harborButton;
    @FXML
    public Button removeButton;
    @FXML
    public javafx.scene.control.Slider numberTokenSlider;

    public Canvas boardCanvas;

    // Mutable list that mirrors the current tile set shown on the canvas.
    private final java.util.List<Tile> tiles = new java.util.ArrayList<>();
    private final java.util.List<de.uniks.stp25.settletp.model.Harbor> harbors = new java.util.ArrayList<>();
    private boolean tileButtonsConfigured = false;

    // Currently selected tile type (defaults to FIELDS = Food)
    private TileType selectedTileType = TileType.FIELDS;

    private enum Mode { PLACE, REMOVE, HARBOR }

    private Mode mode = Mode.PLACE;

    @Inject
    public BoardCanvasService boardCanvasService;
    @Inject
    public BoardGeometryService boardGeometryService;

    @Inject
    FulibFxApp app;

    public static final AppLogger log = AppLogger.of(MapEditorController.class);

    @Inject
    public MapEditorController() {
        // set initial size
        Platform.runLater(() -> {
            app.stage().setWidth(1920);
            app.stage().setHeight(1080);
        });
    }

    /**
     * Fill {@link #tiles} with a full hex grid of the given radius centred on (0,0).
     * The created tiles are of type {@link TileType#SPACER} so that the editor starts
     * with a visible board but can later be replaced by the user.
     */
    private void initializeDefaultGrid(int radius) {
        tiles.clear();
        harbors.clear();

        for (int q = -radius; q <= radius; q++) {
            int r1 = Math.max(-radius, -q - radius);
            int r2 = Math.min(radius, -q + radius);
            for (int r = r1; r <= r2; r++) {
                int y = -q - r; // cube coordinate y (also called "s")
                tiles.add(new Tile(q, y, r, TileType.SPACER, 0));
            }
        }
    }

    // Check six neighbours of axial coordinate for non-spacer tile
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

    @OnRender
    public void render() {
        log.info("MapEditor", "Rendering MapEditorController");

        // Configure tile selector buttons only once (first render call)
        if (!tileButtonsConfigured) {
            configureTileButtons();
            tileButtonsConfigured = true;
        }

        StackPane.setAlignment(buttonsBox, Pos.TOP_RIGHT);
    }

    @FXML
    public void handleSaveButton() {
        log.info("MapEditor", "Save button clicked");
    }

    /* ------------------------------------------------ tile selector -------------------- */

    private void configureTileButtons() {
        java.util.Map<Button, TileType> placeMapping = java.util.Map.of(
            foodTileButton, TileType.FIELDS,
            biofiberTileButton, TileType.PASTURE,
            carbonfiberTileButton, TileType.FOREST,
            alloysTileButton, TileType.HILLS,
            heliumTileButton, TileType.MOUNTAINS
        );

        // List with ALL mode buttons (tile buttons + remove + harbor)
        java.util.List<Button> allButtons = new java.util.ArrayList<>();
        allButtons.addAll(placeMapping.keySet());
        allButtons.add(harborButton);
        allButtons.add(removeButton);

        // --- place mode buttons
        placeMapping.forEach((btn, type) -> btn.setOnAction(evt -> {
            mode = Mode.PLACE;
            selectedTileType = type;
            // Visual feedback
            allButtons.forEach(b -> b.setStyle(""));
            btn.setStyle("-fx-border-color: #ffae00; -fx-border-width: 3px;");
            log.info("MapEditor", "Selected tile type: " + type);
        }));

        // --- remove mode button
        removeButton.setOnAction(evt -> {
            mode = Mode.REMOVE;
            allButtons.forEach(b -> b.setStyle(""));
            removeButton.setStyle("-fx-border-color: #d9534f; -fx-border-width: 3px;");
            log.info("MapEditor", "Remove mode enabled");
        });

        // --- harbor mode button
        harborButton.setOnAction(evt -> {
            mode = Mode.HARBOR;
            allButtons.forEach(b -> b.setStyle(""));
            harborButton.setStyle("-fx-border-color: #007bff; -fx-border-width: 3px;");
            log.info("MapEditor", "Harbor placement mode enabled");
        });

        // initial highlight
        foodTileButton.fire();
    }

    @OnRender(1)
    public void renderCanvas() {
        // Prepare the default board once. When the method is triggered again (e.g. because
        // the controller is re-rendered) we do not want to wipe the user’s changes.
        if (tiles.isEmpty()) {
            initializeDefaultGrid(4);
        }

        // Shrink tiles so a radius-4 board fits comfortably on typical screens.
        boardGeometryService.hexSizeProperty().set(60.0);
        double hexSize = boardGeometryService.hexSizeProperty().get();

        boardCanvasService.init(canvasBox, tiles, harbors);

        Platform.runLater(() -> boardCanvasService.redrawCanvas(hexSize));
        this.boardCanvas = boardCanvasService.getBoardCanvas();
        boardCanvas.setOnMouseClicked(mouseEvent -> {
            double clickX = mouseEvent.getX();
            double clickY = mouseEvent.getY();

            // Translate the click coordinates into the board-local coordinate space where (0,0)
            // represents the centre of the board (hex 0/0). This is the same origin that
            // BoardCanvasService uses when drawing tiles so both conversions are complementary.
            double centreX = boardCanvas.getWidth() / 2.0;
            double centreY = boardCanvas.getHeight() / 2.0;

            javafx.geometry.Point2D localPoint =
                new javafx.geometry.Point2D(clickX - centreX, clickY - centreY);

            // Convert the pixel position to the nearest axial coordinate.
            double size = boardGeometryService.hexSizeProperty().get();
            de.uniks.stp25.settletp.util.HexGridUtil.Axial axial =
                de.uniks.stp25.settletp.util.HexGridUtil.pixelToAxial(localPoint, size);

            // Log click information
            log.info("MapEditor", String.format("Canvas clicked at: %.1f, %.1f → axial %s", clickX,
                clickY, axial));

            Tile existing = tiles.stream()
                .filter(t -> t.x() == axial.q() && t.z() == axial.r())
                .findFirst()
                .orElse(null);

            if (existing == null) {
                // Clicked outside predefined grid – ignore.
                return;
            }

            if (mode == Mode.PLACE) {
                if (existing.type() == TileType.SPACER) {
                    int token = (int) Math.round(numberTokenSlider.getValue());
                    tiles.remove(existing);
                    tiles.add(new Tile(existing.x(), existing.y(), existing.z(), selectedTileType,
                        token));
                }
            } else if (mode == Mode.REMOVE) { // REMOVE mode
                // Reset tile to spacer if not already
                if (existing.type() != TileType.SPACER) {
                    tiles.remove(existing);
                    tiles.add(new Tile(existing.x(), existing.y(), existing.z(), TileType.SPACER,
                        0));
                }
                // Remove any harbor located at this coordinate (irrespective of side)
                harbors.removeIf(h -> h.x() == existing.x() && h.y() == existing.y() && h.z() == existing.z());
            } else if (mode == Mode.HARBOR) {
                int q = existing.x();
                int r = existing.z();
                int y = existing.y();

                // Try to find any harbor at this tile (regardless of side) – max one expected.
                de.uniks.stp25.settletp.model.Harbor harbor = harbors.stream()
                    .filter(h -> h.x() == q && h.y() == y && h.z() == r)
                    .findFirst()
                    .orElse(null);

                if (harbor == null) {
                    // Tile itself must not be SPACER or DESERT
                    if (existing.type() != TileType.SPACER && existing.type() != TileType.DESERT) {
                        // Additionally require at least one neighbouring resource (non spacer)
                        boolean hasResourceNeighbour = hasNonSpacerNeighbour(q, r);
                        if (hasResourceNeighbour) {
                            harbors.add(new de.uniks.stp25.settletp.model.Harbor(q, y, r, null, 1));
                        }
                    }
                } else {
                    // Rotate harbor side
                    int[] sides = {1, 3, 5, 7, 9, 11};
                    int idx = java.util.Arrays.binarySearch(sides, harbor.side());
                    if (idx < 0) {
                        idx = 0;
                    }
                    int newSide = sides[(idx + 1) % sides.length];
                    harbors.remove(harbor);
                    harbors.add(new de.uniks.stp25.settletp.model.Harbor(q, y, r, harbor.type(),
                        newSide));
                }
            }

            boardCanvasService.updateTiles(tiles);
            boardCanvasService.updateHarbors(harbors);
            boardCanvasService.redrawCanvas(size);
        });
    }


}
