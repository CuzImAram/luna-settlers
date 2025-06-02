package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.CityComponent;
import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.controller.ingame.components.SettlementComponent;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;


/**
 * Controller responsible for rendering the game board as a collection of modular components.
 */
@Controller
@Title("SettleTP - In Game")
public class InGameController extends SimpleController {

    public static final AppLogger log = AppLogger.of(InGameController.class);

    @FXML
    private AnchorPane backgroundPane;

    @FXML
    private Pane boardPane;

    @Inject
    public Provider<HexTileComponent> tileComponentProvider;

    @Inject
    public Provider<SettlementComponent> settlementProvider;

    @Inject
    public Provider<CityComponent> cityProvider;

    @Inject
    public Provider<RoadComponent> roadProvider;


    // Use ActiveGameCache to keep game state and map in sync with server events
    @Inject
    public ActiveGameCache activeGameCache;

    @org.fulib.fx.annotation.param.Param("game")
    public Game game;

    private java.util.List<de.uniks.stp25.settletp.model.Tile> tiles;

    @Inject
    public InGameController() {
    }

    private PauseTransition resizeDebounce;

    @FXML
    public void initialize() {
        resizeDebounce = new PauseTransition(Duration.millis(200));
        resizeDebounce.setOnFinished(evt -> renderBoard());
        boardPane.widthProperty().addListener((obs, oldV, newV) -> resizeDebounce.playFromStart());
        boardPane.heightProperty().addListener((obs, oldV, newV) -> resizeDebounce.playFromStart());

        // Activate ActiveGameCache for this game and listen for updates
        if (game != null) {
            activeGameCache.setGameId(game._id());

            // React on map changes coming from cache (initial as well as websocket updates)
            activeGameCache.getMap().addListener((obs, oldValue, newValue) -> {
                if (newValue == null) {
                    log.warn("Map", "ActiveGameCache map is null, cannot render board.");
                    return;
                }
                this.tiles = newValue.tiles();
                renderBoard();
            });

            // If the map is already available, render immediately
            if (activeGameCache.getMap().get() != null) {
                this.tiles = activeGameCache.getMap().get().tiles();
                renderBoard();
            }
        } else {
            System.err.println(
                "InGameController initialized without game parameter – cannot load map.");
        }
    }

    /**
     * Delegate actual board rendering to BoardRenderer to keep controller lean.
     */
    public void renderBoard() {
        BoardRenderer.renderBoard(boardPane,
            tiles,
            tileComponentProvider,
            settlementProvider,
            cityProvider,
            roadProvider);
    }


}
