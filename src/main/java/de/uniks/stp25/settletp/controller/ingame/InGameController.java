package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.CityComponent;
import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.controller.ingame.components.SettlementComponent;
import javafx.fxml.FXML;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Pane;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
// Removed OnRender; using debounced resize instead
import javafx.animation.PauseTransition;
import javafx.util.Duration;

/**
 * Controller responsible for rendering the game board as a collection of modular components.
 */
@Controller
@Title("SettleTP - In Game")
public class InGameController extends SimpleController {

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
        // initial render
        renderBoard();
    }

    /**
     * Delegate actual board rendering to BoardRenderer to keep controller lean.
     */
    public void renderBoard() {
        BoardRenderer.renderBoard(boardPane,
            tileComponentProvider,
            settlementProvider,
            cityProvider,
            roadProvider);
    }


}
