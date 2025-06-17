package de.uniks.stp25.settletp.controller.ingame;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;
import static java.lang.Thread.sleep;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.*;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;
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
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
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
    public StackPane overlayPane;
    @FXML
    public HBox gameOverlayBox;
    // Pane that hosts the rendered board (formerly mapBox in FXML)
    @FXML
    public Pane boardPane;
    @FXML
    public ListView<Map<String, String>> eventLogListView;
    @FXML
    public ListView<Player> playersList;
    @FXML
    public HBox hudBarBox;
    @FXML
    public ImageView chatIcon;
    @FXML
    public CheckBox toggleSoundButton;
    @FXML
    public ImageView profileImage;
    @FXML
    public Label username;
    @FXML
    public Label resourceFoodLabel;
    @FXML
    public Label resourceBiofiberLabel;
    @FXML
    public Label resourceCarbonfiberLabel;
    @FXML
    public Label resourceAlloysLabel;
    @FXML
    public Label resourceHeliumLabel;
    @FXML
    public Label structureHyperlaneLabel;
    @FXML
    public Label structureOutpostLabel;
    @FXML
    public Label structureStarbaseLabel;
    @FXML
    public Label turnLabel;
    @FXML
    public Button burgerMenuButton;
    @FXML
    public VBox fullScreenVbox;

    // -------- Board rendering helpers --------
    @Inject
    public Provider<HudComponent> hudComponentProvider;
    @Inject
    public Provider<PlayerComponent> playerComponentProvider;
    @Inject
    public Provider<HexTileComponent> tileComponentProvider;
    @Inject
    public Provider<TimeDiceComponent> timeDiceComponentProvider;
    @Inject
    public Provider<RoadComponent> roadProvider;
    @Inject
    public Provider<BuildingComponent> buildingProvider;
    @Inject
    public Provider<EventMessageComponent> eventMessageComponentProvider;

    @Inject
    public ActiveGameCache activeGameCache;

    @Inject
    ActiveGameService activeGameService;

    private java.util.List<de.uniks.stp25.settletp.model.Tile> tiles;

    private PauseTransition resizeDebounce;


    @Param("game")
    public Game game;

    ObservableList<Player> players = FXCollections.observableArrayList();
    ObservableList<Map<String, String>> states = FXCollections.observableArrayList();

    @Inject
    App app;

    @Inject
    de.uniks.stp25.settletp.model.token.TokenProvider tokenProvider;

    @Inject
    public InGameController() {
    }

    private void setupBoardRendering() {
        resizeDebounce = new PauseTransition(Duration.millis(200));
        resizeDebounce.setOnFinished(evt -> renderBoard());

        boardPane.widthProperty().addListener((obs, o, n) -> resizeDebounce.playFromStart());
        boardPane.heightProperty().addListener((obs, o, n) -> resizeDebounce.playFromStart());

        if (game == null || !game.started()) {
            return;
        }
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

    @OnInit
    public void init() {
        app.stage().setMaximized(true);
        app.stage().setFullScreen(true);
        activeGameService.init();
        activeGameService.addDispatcher(this);
        // TODO: Add players to set
        players = activeGameCache.getPlayers();
        activeGameCache.getState().addListener((observable, oldValue, newValue) -> {
            states.add(activeGameService.getGameStateLabel());
        });
    }

    // Ensure boardPane is available (injected) before we register listeners

    @OnRender
    public void setupBoard() {
        setupBoardRendering();
    }

    @OnRender(3)
    public void renderHud() {
        HudComponent hudComponent = hudComponentProvider.get();
        app.initAndRender(hudComponent, Map.of(
            "parent", fullScreenVbox,
            "parentOverlay", overlayPane,
            "activeGameCache", activeGameCache
        ));
    }

    private void renderBoard() {
        if (tiles == null || boardPane.getWidth() <= 0 || boardPane.getHeight() <= 0) {
            return;
        }
        if (roadPreviewActive) {
            // Use extended renderBoard that already creates preview-enabled road hitboxes so the
            // preview survives every automatic rerender (window resize, websocket update, ...).
            BoardRenderer.renderBoard(
                boardPane,
                tiles,
                activeGameCache.getBuildings(),
                activeGameCache.getPlayers(),
                true,                                       // enable road preview
                roadPreviewColor,
                data -> {
                    int x = data[0];
                    int y = data[1];
                    int z = data[2];
                    int side = data[3];
                    String action = (currentFoundingAction != null) ? currentFoundingAction :
                        "founding-road-1";
                    activeGameService.createBuilding(action,
                        new CreateBuildingDto(x, y, z, side, BuildingEnum.ROAD));
                    // Once the user has placed the road, we can disable the preview.
                    deactivateRoadPreview();
                },
                tileComponentProvider,
                buildingProvider,
                roadProvider
            );
        } else {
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

        // After every board re-render we must re-attach the settlement preview handlers because
        // all hitbox nodes were recreated. Do this only when the settlement preview is currently
        // active and the road preview is inactive (mutually exclusive modes).
        if (settlementPreviewActive && !roadPreviewActive) {
            activateSettlementPreview();
        }
    }

    @OnRender(1)
    public void renderTimeDice() {
        TimeDiceComponent timeDiceComponent = timeDiceComponentProvider.get();
        app.initAndRender(timeDiceComponent, Map.of("parent", gameOverlayBox));
    }

    // ______ Event and Turn handler ________
    @OnEvent("founding-roll")
    private void handleFoundingRoll(Map<String, Object> event1) {
        activateRoadPreview();
        activateSettlementPreview();
        log.info("Event", "Founding roll event received: {}", event1);
        activeGameService.rollDiceForFounding();
    }

    @OnEvent("founding-settlement-1")
    private void handleFoundingSettlement1(Map<String, Object> event) {
        currentFoundingAction = "founding-settlement-1";
        event.get("type"); // Just to ensure the event is processed
        // reset any previous previews so building preview starts fresh
        deactivateRoadPreview();
        deactivateSettlementPreview();
        activateSettlementPreview();
        setFoundingSettlement1Text();
    }

    @OnEvent("founding-road-1")
    private void handleFoundingRoad() {
        currentFoundingAction = "founding-road-1";
        deactivateSettlementPreview();
        // reset previous road preview so it can be reactivated
        deactivateRoadPreview();
        activateRoadPreview();
        setFoundingRoad1Text();

    }

    @OnEvent("founding-settlement-2")
    private void handleFoundingSettlement2() {
        currentFoundingAction = "founding-settlement-2";
        deactivateRoadPreview();
        deactivateSettlementPreview();
        activateSettlementPreview();
        setFoundingSettlement2Text();
    }

    @OnEvent("founding-road-2")
    private void handleFoundingRoad2() {
        currentFoundingAction = "founding-road-2";
        deactivateSettlementPreview();
        // reset previous road preview so it can be reactivated
        deactivateRoadPreview();
        activateRoadPreview();
        setFoundingRoad2Text();
    }

    @OnEvent("roll")
    private void handleRoll() {
        activeGameService.rollDice();
        setRollText();
    }

    @OnEvent("build")
    private void handleBuild() {
        pauseForDiceResult();
    }

    @OnEvent("not-my-turn")
    private void handleNotMyTurn() {
        String action = activeGameService.getGameStateLabel().get("action");
        switch (action) {
            case "founding-settlement-1" -> setFoundingSettlement1Text();
            case "founding-settlement-2" -> setFoundingSettlement2Text();
            case "founding-road-1" -> setFoundingRoad1Text();
            case "founding-road-2" -> setFoundingRoad2Text();
            case "roll" -> setRollText();
            case "build" -> pauseForDiceResult();
        }
    }

    private void pauseForDiceResult() {
        double delay = TimeDiceComponent.getDiceResultViewDurationMilli();
        PauseTransition pause = new PauseTransition(Duration.millis(delay));
        pause.setOnFinished(event -> {
            setBuildText();
            log.info("Ingame", "Pause done, setting build text");
        });
        pause.play();
    }

    private void setFoundingSettlement1Text() {
        turnLabel.setText(activeGameService.getGameStateLabel().get("name") + "'s Turn: " + "Founding First Outpost");
    }

    private void setFoundingRoad1Text() {
        turnLabel.setText(activeGameService.getGameStateLabel().get("name") + "'s Turn: " + "Founding First Hyperlane");
    }

    private void setFoundingSettlement2Text() {
        turnLabel.setText(activeGameService.getGameStateLabel().get("name") + "'s Turn: " + "Founding Second Outpost");
    }

    private void setFoundingRoad2Text() {
        turnLabel.setText(activeGameService.getGameStateLabel().get("name") + "'s Turn: " + "Founding Second Hyperlane");
    }

    private void setRollText() {
        turnLabel.setText(activeGameService.getGameStateLabel().get("name") + "'s Turn: " + "Rolling...");
    }

    private void setBuildText() {
        turnLabel.setText(activeGameService.getGameStateLabel().get("name") + "'s Turn: " + "Building...");
    }

    /* -------------------------- preview support --------------------------- */

    private boolean roadPreviewActive = false;
    private boolean settlementPreviewActive = false;

    /**
     * The colour that should be used for the current road preview. Determined when the preview is
     * first activated and reused on every subsequent board re-render so the preview does not get
     * lost.
     */
    private Color roadPreviewColor = Color.LIGHTGRAY;

    /**
     * Holds the action string that must be sent to the server when the user confirms the currently
     * active preview (e.g. "founding-settlement-1", "founding-road-1", …). The value is set by the
     * corresponding @OnEvent handler right before the preview gets activated so the interaction
     * handler of every temporary hitbox can reference it when the user clicks.
     */
    private String currentFoundingAction = null;

    private void activateRoadPreview() {
        if (roadPreviewActive) {
            // reset existing preview so it can be reactivated
            deactivateRoadPreview();
        }
        roadPreviewActive = true;
        if (settlementPreviewActive) {
            deactivateSettlementPreview();
        }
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
        // Remember colour so that subsequent board re-renders can recreate the preview.
        this.roadPreviewColor = ownColor.get();

        int enabled = 0;
        for (javafx.scene.Node n : boardPane.getChildren()) {
            if (n instanceof RoadComponent rc && !rc.isRoadVisible()) {
                rc.enablePreview(ownColor.get());
                // Attach click handler to send building to server
                rc.setInteractHandler(evt -> {
                    int[] data = (int[]) rc.getUserData();
                    int x = data[0], y = data[1], z = data[2], side = data[3];
                    String action = (currentFoundingAction != null) ? currentFoundingAction :
                        "founding-road-1";
                    activeGameService.createBuilding(action,
                        new CreateBuildingDto(x, y, z, side, BuildingEnum.ROAD));
                    deactivateRoadPreview();
                    evt.consume();
                });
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

        // Trigger a rerender without the preview visuals so the board state is clean.
        renderBoard();
    }

    private void activateSettlementPreview() {
        if (settlementPreviewActive) {
            // reset existing preview so it can be reactivated
            deactivateSettlementPreview();
        }
        settlementPreviewActive = true;
        if (roadPreviewActive) {
            deactivateRoadPreview();
        }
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
            if (n instanceof BuildingComponent bc && bc.getBuildingType() == BuildingType.NONE) {
                bc.enablePreview(ownColor.get(), BuildingType.SETTLEMENT);
                // on click, place settlement via service and exit preview mode
                bc.setInteractHandler(evt -> {
                    int[] data = (int[]) bc.getUserData();
                    int x = data[0], y = data[1], z = data[2], cornerIdx = data[3];
                    int side = de.uniks.stp25.settletp.util.HexGridUtil.cornerIndexToApiSide(
                        cornerIdx);
                    String action = (currentFoundingAction != null) ? currentFoundingAction :
                        "founding-settlement-1";
                    activeGameService.createBuilding(action,
                        new CreateBuildingDto(x, y, z, side, BuildingEnum.SETTLEMENT));
                    deactivateSettlementPreview();
                    evt.consume();
                });
                enabled++;
            }
        }
        log.info("Preview", "Settlement preview enabled on {} hitboxes", enabled);
    }

    private void deactivateSettlementPreview() {
        if (!settlementPreviewActive) {
            return;
        }
        settlementPreviewActive = false;
        for (javafx.scene.Node n : boardPane.getChildren()) {
            if (n instanceof BuildingComponent bc && bc.getBuildingType() == BuildingType.NONE) {
                bc.disablePreview();
            }
        }
        log.info("Preview", "Settlement preview disabled");
    }

    @OnRender(1)
    public void renderPlayerList() {
        configureListView(app, playersList, players,
            player -> {
                var user = activeGameCache.getUsers().get(player.userId());
                if (user == null) {
                    log.warn("InGameController", "User for player {} is null, skipping render.",
                        player.userId());
                    // fill with placeholder User until actual user is loaded
                    user = new User(player.userId(), "", "online", "", "", null);
                }
                return app.initAndRender(playerComponentProvider.get(),
                    Map.of("player", player, "user", user));
            },
            Comparator.comparing(player -> {
                var user = activeGameCache.getUsers().get(player.userId());
                return user != null && user.name() != null ? user.name() : "";
            })
        );
    }

    @OnRender(1)
    public void renderEventLog() {
        configureListView(app, eventLogListView, states, state -> {
            return app.initAndRender(eventMessageComponentProvider.get(), Map.of("state", state));
        });
    }

}