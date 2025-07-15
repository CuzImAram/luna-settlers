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
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.event.OnRender;

@Controller
public class MapEditorController extends SimpleController {

    @FXML
    public VBox canvasBox;
    @FXML
    public Button saveButton;

    public Canvas boardCanvas;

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

    @OnRender
    public void render() {
        log.info("MapEditor", "Rendering MapEditorController");
    }

    @FXML
    public void handleSaveButton() {
        log.info("MapEditor", "Save button clicked");
    }

    @OnRender(1)
    public void renderCanvas() {
        boardCanvasService.init(canvasBox, List.of(new Tile(0, 0, 0, TileType.DESERT, 8)),
            List.of());
        Platform.runLater(() -> {
            boardCanvasService.redrawCanvas(100);
        });
        this.boardCanvas = boardCanvasService.getBoardCanvas();
        boardCanvas.setOnMouseClicked(mouseEvent -> {
            log.info("MapEditor",
                "Canvas clicked at: " + mouseEvent.getX() + ", " + mouseEvent.getY());
            log.info("MapEditor",
                "size: " + boardCanvas.getWidth() + "x" + boardCanvas.getHeight());
        });
    }


}
