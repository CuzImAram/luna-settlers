package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.services.MapEditorService;
import de.uniks.stp25.settletp.util.AppLogger;

import java.util.ArrayList;
import java.util.List;
import javafx.application.Platform;
import de.uniks.stp25.settletp.util.HexGridUtil;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Controller
public class MapEditorController extends SimpleController {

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
    public javafx.scene.control.TextField mapNameField;
    @FXML
    public javafx.scene.control.ComboBox<String> numberTokenBox;

    public Canvas boardCanvas;

    private de.uniks.stp25.settletp.controller.menu.components.HarborPopupComponent harborPopup;

    // Mutable list that mirrors the current tile set shown on the canvas.
    @Inject
    public de.uniks.stp25.settletp.services.MapEditorService editorService;
    private boolean tileButtonsConfigured = false;
    private boolean numberTokenBoxConfigured = false;

    // Currently selected tile type (defaults to FIELDS = Food)
    private TileType selectedTileType = TileType.FIELDS;

    private enum Mode { PLACE, REMOVE, HARBOR }

    private Mode mode = Mode.PLACE;

    @Inject
    public BoardGeometryService boardGeometryService;

    @Inject
    FulibFxApp app;

    @Param("map")
    MapTemplate mapTemplate;

    List<Tile> tiles = new ArrayList<>();
    List<Harbor> harbors = new ArrayList<>();

    public static final AppLogger log = AppLogger.of(MapEditorController.class);

    @Inject
    public MapEditorController() {
        // set initial size
        Platform.runLater(() -> {
            app.stage().setWidth(1920);
            app.stage().setHeight(1080);
        });
    }

    /* ---------------------------------------------- number token combo box ----------- */
    private void configureNumberTokenBox() {
        java.util.List<String> tokens = new java.util.ArrayList<>();
        for (int i = 2; i <= 12; i++) {
            tokens.add(String.valueOf(i));
        }
        tokens.add("Random");
        numberTokenBox.getItems().addAll(tokens);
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
            for (TileTemplate t: mapTemplate.tiles()){
                tiles.add(new Tile(t.x(),t.y(), t.z(),t.type(), Integer.parseInt(t.numberToken())));
            }
            for (HarborTemplate h: mapTemplate.harbors()){
                harbors.add(new Harbor(h.x(), h.y(), h.z(), h.type(), h.side()));
            }
        }


        // In a BorderPane the buttonsBox is already placed on the right. Ensure it sticks to the top.
        BorderPane.setAlignment(buttonsBox, Pos.TOP_RIGHT);
    }

    @FXML
    public void handleSaveButton() {
        log.info("MapEditor", "Save button clicked");
        String name = mapNameField.getText();
        List<TileTemplate> tileTemplates = new ArrayList<>();
        List<HarborTemplate> harborTemplates = new ArrayList<>();
        editorService.saveMap(name, mapTemplate._id());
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
            java.util.Map.entry(randomTileButton, TileType.RANDOM)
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
            // No visual border highlighting anymore – ensure previous styles cleared
            allButtons.forEach(b -> b.setStyle(""));
            log.info("MapEditor", "Selected tile type: " + type);
        }));

        // --- remove mode button
        removeButton.setOnAction(evt -> {
            mode = Mode.REMOVE;
            allButtons.forEach(b -> b.setStyle(""));
            log.info("MapEditor", "Remove mode enabled");
        });

        // --- harbor mode button
        harborButton.setOnAction(evt -> {
            mode = Mode.HARBOR;
            allButtons.forEach(b -> b.setStyle(""));
            log.info("MapEditor", "Harbor placement mode enabled");
        });

        // initial highlight
        foodTileButton.fire();
    }


    private void initHarborPopup() {
        if (harborPopup != null) {
            return;
        }

        // create and render the popup component via FulibFX to enable DI
        harborPopup = (de.uniks.stp25.settletp.controller.menu.components.HarborPopupComponent)
            app.initAndRender(new de.uniks.stp25.settletp.controller.menu.components.HarborPopupComponent(),
                java.util.Map.of());

        harborPopup.setManaged(false); // allow absolute positioning
        pane.getChildren().add(harborPopup);
        BorderPane.setAlignment(harborPopup, Pos.TOP_LEFT);
    }

    private Harbor currentPopupHarbor;

    @OnRender(1)
    public void renderCanvas() {
        // Shrink tiles so a radius-4 board fits comfortably on typical screens.
        boardGeometryService.hexSizeProperty().set(60.0);

        // Initialise editor service on first call
        if (boardCanvas == null) {
            editorService.initialize(canvasBox,tiles, harbors);
            this.boardCanvas = editorService.canvasService.getBoardCanvas();
        }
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
            HexGridUtil.Axial axial = HexGridUtil.pixelToAxial(localPoint, size);

            // Log click information
            log.info("MapEditor", String.format("Canvas clicked at: %.1f, %.1f → axial %s", clickX,
                clickY, axial));

            int token;
            String sel = numberTokenBox.getValue();
            if (sel == null || sel.equalsIgnoreCase("Random")) {
                token = 0; // special marker for random later
            } else {
                token = Integer.parseInt(sel);
            }
            editorService.handleCanvasClick(mouseEvent.getX(), mouseEvent.getY(),
                MapEditorService.Mode.valueOf(mode.name()), selectedTileType, token);

            // Harbor popup handling
            initHarborPopup();
            Harbor clickedHarbor = editorService.findHarborByDisplayTile(axial.q(), axial.r());
            if (clickedHarbor != null) {
                currentPopupHarbor = clickedHarbor;
                harborPopup.showForHarbor(clickedHarbor, editorService);

                // Position popup at click location (scene coordinates → pane local)
                javafx.geometry.Point2D local = pane.sceneToLocal(mouseEvent.getSceneX(), mouseEvent.getSceneY());
                harborPopup.setLayoutX(local.getX());
                harborPopup.setLayoutY(local.getY());

                log.info("MapEditor", String.format("Harbor at display tile %s clicked → popup opened", axial));
            } else if (harborPopup != null) {
                harborPopup.hidePopup();
                log.info("MapEditor", "Clicked tile has no harbor – popup hidden");
            }
        });
    }


}
