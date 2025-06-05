package de.uniks.stp25.settletp.controller.ingame;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.BuildingComponent;
import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import de.uniks.stp25.settletp.controller.ingame.components.PlayerComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;


/**
 * Controller responsible for rendering the game board as a collection of modular components.
 */
@Controller
@Title("SettleTP - In Game")
public class InGameController extends SimpleController {

    public static final AppLogger log = AppLogger.of(InGameController.class);

    @FXML
    public Button chatButton;
    @FXML
    public HBox gameOverlayBox;
    // Pane that hosts the rendered board (formerly mapBox in FXML)
    @FXML
    public Pane boardPane;
    @FXML
    public VBox eventLogBox;
    @FXML
    public ListView<User> playersList;
    @FXML
    public HBox hudBarBox;

    // -------- Board rendering helpers --------
    @Inject
    public Provider<HexTileComponent> tileComponentProvider;

  ObservableList<User> players = FXCollections.observableArrayList();

    @Inject
    public Provider<RoadComponent> roadProvider;

    @Inject
    public ActiveGameCache activeGameCache;

    @Inject
    ActiveGameService activeGameService;

    private java.util.List<de.uniks.stp25.settletp.model.Tile> tiles;

    private PauseTransition resizeDebounce;


    @Param("game")
    public Game game;

    ObservableSet<User> players = FXCollections.observableSet();

    @Inject
    App app;

    @Inject
    de.uniks.stp25.settletp.model.token.TokenProvider tokenProvider;

    @Inject
    public InGameController() {
    }

    private void setupBoardRendering() {
        if (boardPane == null) {
            return; // boardPane not yet injected
        }
        resizeDebounce = new PauseTransition(Duration.millis(200));
        resizeDebounce.setOnFinished(evt -> renderBoard());

        boardPane.widthProperty().addListener((obs, o, n) -> resizeDebounce.playFromStart());
        boardPane.heightProperty().addListener((obs, o, n) -> resizeDebounce.playFromStart());

        if (game != null) {
            activeGameCache.setGameIDandInit(game._id());

            activeGameCache.getMap().addListener((obs, oldVal, newVal) -> {
                if (newVal != null) {
                    tiles = newVal.tiles();
                    renderBoard();
                }
            });

            // Re-render board whenever a building gets added/updated/removed so visuals stay in
            // sync with the authoritative game state.
            activeGameCache.getBuildings()
                .addListener((javafx.collections.ListChangeListener<Building>) change -> {
                    // multiple changes might be batched – a single rerender at the end is enough
                    while (change.next()) {
                        // ignore specifics, just rerender after modifications
                    }
                    renderBoard();
                });

            if (activeGameCache.getMap().get() != null) {
                tiles = activeGameCache.getMap().get().tiles();
                renderBoard();
            }
        }
    }

    @OnInit
    public void init() {
        //app.stage().setMaximized(true);
        //app.stage().setFullScreen(true);
        activeGameService.init();
        activeGameService.addDispatcher(this);
        // TODO: Add players to set
    }

    // Ensure boardPane is available (injected) before we register listeners
    @FXML
    public void initialize() {
        setupBoardRendering();
    }

    private void renderBoard() {
        if (tiles == null || boardPane.getWidth() <= 0 || boardPane.getHeight() <= 0) {
            return;
        }
        BoardRenderer.renderBoard(
            boardPane,
            tiles,
            activeGameCache.getBuildings(),
            activeGameCache.getPlayers(),
            tileComponentProvider,
            buildingProvider,
            roadProvider
        );
    }

    @OnRender(1)
    public void renderPlayerList() {
        configureListView(app, playersList, players,
            user -> app.initAndRender(new PlayerComponent(), Map.of("user", user)));
    }



    // ______ Event and Turn handler ________
    @OnEvent("founding-roll")
    private void handleFoundingRoll() {
        System.out.println("Founding roll event received");
        Button button = new Button("Rool Dice");
        eventLogBox.getChildren().add(button);
        button.setOnMouseClicked(event -> {
            handleRollDiceForFounding(event);
            eventLogBox.getChildren().remove(button);
        });
    }

    private void handleRollDiceForFounding(MouseEvent mouseEvent) {
        activeGameService.rollDiceForFounding();
    }

    @OnEvent("founding-settlement-1")
    private void handleFoundingSettlement1() {
        CreateBuildingDto building = new CreateBuildingDto(
                0,   // x
                0,   // y  (x+y+z=0)
                0,   // z
                0,   // corner index 0..5
                BuildingEnum.SETTLEMENT
        );
    }

    @OnEvent("founding-road-1")
    private void handleFoundingRoad() {
        CreateBuildingDto building = new CreateBuildingDto(
                0,
                0,
                0,
                11, // edge index 0..5 (adjacent to corner 0 on left)
                BuildingEnum.ROAD
        );
    }
    @OnEvent("founding-settlement-2")
    private void handleFoundingSettlement2() {
        CreateBuildingDto building = new CreateBuildingDto(
                1,   // x
                -1,  // y
                0,   // z (1 + -1 + 0 = 0)
                0,   // corner index
                BuildingEnum.SETTLEMENT
        );
    }

    @OnEvent("founding-road-2")
    private void handleFoundingRoad2() {
        CreateBuildingDto building = new CreateBuildingDto(
                1,
                -1,
                0,
                11,
                BuildingEnum.ROAD
        );
    }

    /* -------------------------- preview support --------------------------- */
    private boolean roadPreviewActive = false;

    private void activateRoadPreview() {
        if (roadPreviewActive) {
            log.error("Preview", "Preview already active");
            return;
        }
        roadPreviewActive = true;

        // Determine own player colour
        AtomicReference<Color> ownColor = new AtomicReference<>(Color.LIGHTGREEN);
        if (tokenProvider != null && tokenProvider.getCurrentUser() != null) {
            String myId = tokenProvider.getCurrentUser()._id();
            activeGameCache.getPlayers().stream()
                .filter(p -> myId.equals(p.userId()))
                .findFirst()
                .ifPresent(p -> {
                    try {
                        ownColor.set(Color.web(p.color() == null ? "#00ff00" : p.color()));
                    } catch (IllegalArgumentException ignored) {
                    }
                });
        }

        int enabled = 0;
        for (javafx.scene.Node n : boardPane.getChildren()) {
            if (n instanceof RoadComponent rc && !rc.isRoadVisible()) {
                rc.enablePreview(ownColor.get());
                enabled++;
            }
        }
        log.info("Preview", "Road preview enabled on {} hitboxes", enabled);
    }

    private void deactivateRoadPreview() {
        if (!roadPreviewActive) {
            return;
        }
        roadPreviewActive = false;
        for (javafx.scene.Node n : boardPane.getChildren()) {
            if (n instanceof RoadComponent rc) {
                rc.disablePreview();
            }
        }
        log.info("Preview", "Road preview disabled");
    }
  @OnRender(1)
  public void renderPlayerList() {
    configureListView(app, playersList, players, user -> app.initAndRender(new PlayerComponent(), Map.of("user", user)), Comparator.comparing(User::name));
  }
}
