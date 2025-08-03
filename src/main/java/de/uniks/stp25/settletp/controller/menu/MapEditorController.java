package de.uniks.stp25.settletp.controller.menu;

import static javafx.util.Duration.millis;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.menu.components.HarborPopupComponent;
import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.HarborTemplate;
import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.TileTemplate;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.services.MapEditorService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Controller
public class MapEditorController extends SimpleController {

    public static final AppLogger log = AppLogger.of(MapEditorController.class);
    /* ---------------------------------------------- layout constants --------------- */
    private static final double HEX_MARGIN = 0.95; // 5 % safety margin around the board
    private static final double MIN_HEX_SIZE = 5.0;
    private static final double MAX_HEX_SIZE = 150.0;
    final List<Tile> tiles = new ArrayList<>();
    final List<Harbor> harbors = new ArrayList<>();
    @FXML
    public BorderPane pane;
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
    public Button desertTileButton;
    @FXML
    public Button randomTileButton;
    @FXML
    public Button harborButton;
    @FXML
    public Button removeButton;
    @FXML
    public TextField mapNameField;
    @FXML
    public ComboBox<String> numberTokenBox;
    public Canvas boardCanvas;
    // Mutable list that mirrors the current tile set shown on the canvas.
    @Inject
    public MapEditorService editorService;
    @Inject
    public BoardGeometryService boardGeometryService;
    @FXML
    Button saveAsCopyButton;
    @Inject
    FulibFxApp app;
    @Param("map")
    MapTemplate mapTemplate;
    private HarborPopupComponent harborPopup;
    private boolean tileButtonsConfigured = false;
    private boolean numberTokenBoxConfigured = false;
    // Currently selected tile type (defaults to FIELDS = Food)
    private TileType selectedTileType = TileType.FIELDS;
    private Mode mode = Mode.PLACE;

    @Inject
    public MapEditorController() {
    }

    public void handleSaveAsCopy() {
        log.info("MapEditor", "Save as copy button clicked");
        String name = mapNameField.getText();
        editorService.saveMapAsCopy(name);

        editorService.destroy();
        boardCanvas = null;

        // Navigate back to the map overview menu after saving
        app.show("/login/mainMenu/editMenu");
    }

    /* ---------------------------------------------- number token combo box ----------- */
    private void configureNumberTokenBox() {
        java.util.List<String> tokens = new java.util.ArrayList<>();
        for (int i = 2; i <= 12; i++) {
            if (i == 7) {
                continue; // skip 7, as it is the robber token
            }
            tokens.add(String.valueOf(i));
        }
        tokens.add("?");

        numberTokenBox.getItems().addAll(tokens);

        // Apply custom styling defined in CSS
        numberTokenBox.getStyleClass().add("number-token-box");

        // Fallback inline styling in case the stylesheet has not been loaded
        numberTokenBox.setStyle("-fx-background-color: #333333; -fx-text-fill: white;");

        // Make the combo box height equal to the resource tile buttons for visual consistency
        double btnHeight = foodTileButton.getPrefHeight() > 0 ? foodTileButton.getPrefHeight()
            : foodTileButton.getHeight();
        if (btnHeight > 0) {
            numberTokenBox.setPrefHeight(btnHeight);
            numberTokenBox.setMinHeight(btnHeight);
            numberTokenBox.setMaxHeight(btnHeight);
        }

        // Keep the width compact so it aligns nicely with the buttons column
        numberTokenBox.setPrefWidth(80);
        numberTokenBox.setMaxWidth(80);

        numberTokenBox.setValue("6"); // default
    }


    @OnRender
    public void render() {
        log.info("MapEditor", "Rendering MapEditorController");

        // Configure tile selector buttons only once (first render call)
        if (!tileButtonsConfigured) {
            configureTileButtons();
            tileButtonsConfigured = true;
        }

        if (!numberTokenBoxConfigured) {
            configureNumberTokenBox();
            numberTokenBoxConfigured = true;
        }

        if (mapTemplate != null) {
            for (TileTemplate t : mapTemplate.tiles()) {
                int token;
                if ("random".equalsIgnoreCase(t.numberToken())) {
                    token = 0;
                } else {
                    try {
                        token = Integer.parseInt(t.numberToken());
                    } catch (NumberFormatException e) {
                        token = 0;
                    }
                }
                tiles.removeIf(ex -> ex.x() == t.x() && ex.y() == t.y() && ex.z() == t.z());
                tiles.add(new Tile(t.x(), t.y(), t.z(), t.type(), token));
            }
            for (HarborTemplate h : mapTemplate.harbors()) {
                harbors.add(new Harbor(h.x(), h.y(), h.z(), h.type(), h.side()));
            }
        }
        if (mapTemplate != null && mapTemplate.name() != null) {
            this.mapNameField.setText(mapTemplate.name());
        } else {
            this.mapNameField.setText("Untitled Map");
        }

        // In a BorderPane the buttonsBox is already placed on the right. Ensure it sticks to the top.
        BorderPane.setAlignment(buttonsBox, Pos.TOP_RIGHT);
    }

    @FXML
    public void handleSaveButton() {
        log.info("MapEditor", "Save button clicked");
        String name = mapNameField.getText();
        editorService.saveMap(name, mapTemplate._id());

        editorService.destroy();
        boardCanvas = null;

        // Navigate back to the map overview menu after saving
        app.show("/login/mainMenu/editMenu");
    }

    @FXML
    public void handleBackButton() {
        log.info("MapEditor", "Back button clicked");
        // Navigate back to the map overview menu
        app.show("/login/mainMenu/editMenu");
    }

    /* ------------------------------------------------ tile selector -------------------- */

    private void configureTileButtons() {
        java.util.Map<Button, TileType> placeMapping = java.util.Map.ofEntries(
            java.util.Map.entry(desertTileButton, TileType.DESERT),
            java.util.Map.entry(foodTileButton, TileType.FIELDS),
            java.util.Map.entry(biofiberTileButton, TileType.PASTURE),
            java.util.Map.entry(carbonfiberTileButton, TileType.FOREST),
            java.util.Map.entry(alloysTileButton, TileType.HILLS),
            java.util.Map.entry(heliumTileButton, TileType.MOUNTAINS),
            java.util.Map.entry(randomTileButton, TileType.RANDOM));

        // List with ALL mode buttons (tile buttons + remove + harbor)
        List<Button> allButtons = new ArrayList<>(placeMapping.keySet());
        allButtons.add(harborButton);
        allButtons.add(removeButton);

        // --- place mode buttons
        placeMapping.forEach((btn, type) -> btn.setOnAction(evt -> {
            mode = Mode.PLACE;
            selectedTileType = type;
            // reset styles
            allButtons.forEach(b -> b.setStyle(""));
            // highlight selected
            btn.setStyle("-fx-background-color: #72817D;");
            log.info("MapEditor", "Selected tile type: " + type);
        }));

        // --- remove mode button
        removeButton.setOnAction(evt -> {
            mode = Mode.REMOVE;
            allButtons.forEach(b -> b.setStyle(""));
            removeButton.setStyle("-fx-background-color: #72817D;");
            log.info("MapEditor", "Remove mode enabled");
        });

        // --- harbor mode button
        harborButton.setOnAction(evt -> {
            mode = Mode.HARBOR;
            allButtons.forEach(b -> b.setStyle(""));
            harborButton.setStyle("-fx-background-color: #72817D;");
            log.info("MapEditor", "Harbor placement mode enabled");
        });

        // initial highlight
        foodTileButton.fire();
    }


    private void initHarborPopup() {
        if (harborPopup != null) {
            return;
        }

        harborPopup = app.initAndRender(new HarborPopupComponent());
        harborPopup.setManaged(false); // allow absolute positioning

        // Add to the top level of the BorderPane as an overlay
        // This ensures it renders above all other content
        if (pane.getParent() instanceof javafx.scene.layout.Pane parentPane) {
            parentPane.getChildren().add(harborPopup);
        } else {
            // Fallback: create a StackPane wrapper to ensure proper layering
            javafx.scene.layout.StackPane overlay = new javafx.scene.layout.StackPane();
            overlay.setPickOnBounds(false); // Allow clicks to pass through
            overlay.getChildren().add(harborPopup);
            pane.getChildren().add(overlay);
        }
    }

    @OnRender(1)
    public void renderCanvas() {
        // Hex size will be calculated dynamically after canvas is available.

        // Initialise editor service on first call
        if (boardCanvas == null) {
            editorService.initialize(canvasBox, tiles, harbors);
            this.boardCanvas = editorService.canvasService.getBoardCanvas();

            // Recalculate hex size if canvas is resized
            ChangeListener<Number> resizeListener = (obs, o, n) -> recalcHexSize();
            boardCanvas.widthProperty().addListener(resizeListener);
            boardCanvas.heightProperty().addListener(resizeListener);
            recalcHexSize();

            // Ensure a second recalculation after the initial JavaFX layout pass to catch
            // the final canvas size once the scene is shown.
            javafx.application.Platform.runLater(this::recalcHexSize);
        }
        boardCanvas.setOnMouseClicked(mouseEvent -> {
            double clickX = mouseEvent.getX();
            double clickY = mouseEvent.getY();

            // Translate the click coordinates into the board-local coordinate space where (0,0)
            // represents the centre of the board (hex 0/0). This is the same origin that
            // BoardCanvasService uses when drawing tiles so both conversions are complementary.
            double centreX = boardCanvas.getWidth() / 2.0;
            double centreY = boardCanvas.getHeight() / 2.0;

            javafx.geometry.Point2D localPoint = new javafx.geometry.Point2D(clickX - centreX,
                clickY - centreY);

            // Convert the pixel position to the nearest axial coordinate.
            double size = boardGeometryService.hexSizeProperty().get();
            Axial axial = HexCoordUtil.pixelToAxial(localPoint, size);

            // Log click information
            log.info("MapEditor",
                String.format("Canvas clicked at: %.1f, %.1f → axial %s", clickX, clickY, axial));

            String sel = numberTokenBox.getValue();
            int token;
            if (sel == null) {
                token = 6;
            } else if ("Random".equalsIgnoreCase(sel)) {
                token = 0;
            } else {
                try {
                    token = Integer.parseInt(sel);
                } catch (NumberFormatException e) {
                    token = 0; // Fallback
                }
            }
            editorService.handleCanvasClick(mouseEvent.getX(), mouseEvent.getY(),
                MapEditorService.Mode.valueOf(mode.name()), selectedTileType, token);

            // Harbor popup handling
            initHarborPopup();
            Harbor clickedHarbor = editorService.findHarborByDisplayTile(axial.q(), axial.r());
            if (clickedHarbor != null) {
                harborPopup.showForHarbor(clickedHarbor, editorService);

                // Position popup at click location (scene coordinates → pane local)
                javafx.geometry.Point2D local = pane.sceneToLocal(mouseEvent.getSceneX(),
                    mouseEvent.getSceneY());
                harborPopup.setLayoutX(local.getX());
                harborPopup.setLayoutY(local.getY());

                log.info("MapEditor",
                    String.format("Harbor at display tile %s clicked → popup opened", axial));
            } else if (harborPopup != null) {
                harborPopup.hidePopup();
                log.info("MapEditor", "Clicked tile has no harbor – popup hidden");
            }
        });
    }

    @OnRender(3)
    public void renderTiles() {
        PauseTransition pt =
            new PauseTransition(millis(100));
        pt.setOnFinished(e -> {
            double size = boardGeometryService.hexSizeProperty().get();
            editorService.canvasService.setOffset(
                editorService.canvasService.getBoardCanvas().getWidth() / 2,
                editorService.canvasService.getBoardCanvas().getHeight() / 2);
            Platform.runLater(() -> editorService.canvasService.redrawCanvas(size));
        });
        pt.play();
    }

    /**
     * Dynamically calculates an appropriate hex radius so that the entire map fits inside the
     * current canvas size. Works by determining the board radius (maximum cube distance from the
     * origin across all tiles) and choosing the largest hex size that satisfies both width and
     * height constraints.
     */
    private void recalcHexSize() {
        if (boardCanvas == null || editorService == null) {
            return;
        }

        double availableW = boardCanvas.getWidth() * HEX_MARGIN;
        double availableH = boardCanvas.getHeight() * HEX_MARGIN;
        if (availableW <= 0 || availableH <= 0) {
            return; // layout not ready yet
        }

        int radius = computeBoardRadius();

        // Conservative formulas for pointy-top hex grids
        // totalWidth  = sqrt(3) * size * (2R + 1)
        // totalHeight = size * (3R + 2)
        double sizeByWidth = availableW / (HexCoordUtil.SQRT3 * (2 * radius + 1));
        double sizeByHeight = availableH / (3 * radius + 2);

        double size = Math.floor(Math.min(sizeByWidth, sizeByHeight));

        // Clamp to sensible limits
        if (size < MIN_HEX_SIZE) {
            size = MIN_HEX_SIZE;
        } else if (size > MAX_HEX_SIZE) {
            size = MAX_HEX_SIZE;
        }

        boardGeometryService.hexSizeProperty().set(size);
    }

    /**
     * Calculates the logical board radius that needs to be displayed. It inspects all tiles and
     * harbors currently known to the editor and takes the maximum cube-coordinate distance from the
     * origin, then adds a safety buffer of +1 so that outer borders are never clipped. The radius
     * is clamped to a minimum of 4 to guarantee a reasonable default grid even for empty maps.
     */
    private int computeBoardRadius() {
        int max = tiles.stream()
            .mapToInt(t -> Math.max(Math.max(Math.abs(t.x()), Math.abs(t.y())), Math.abs(t.z())))
            .max().orElse(0);

        int harborMax = harbors.stream()
            .mapToInt(h -> Math.max(Math.max(Math.abs(h.x()), Math.abs(h.y())), Math.abs(h.z())))
            .max().orElse(0);

        int radius = Math.max(max, harborMax) + 1; // +1 safety buffer

        if (radius < 4) {
            radius = 4;
        }
        return radius;
    }

    @OnDestroy
    public void onDestroy() {
        if (editorService != null) {
            this.editorService.destroy();
        }
        boardCanvas = null;
    }

    private enum Mode {PLACE, REMOVE, HARBOR}
}
