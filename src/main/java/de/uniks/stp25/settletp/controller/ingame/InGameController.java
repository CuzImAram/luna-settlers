package de.uniks.stp25.settletp.controller.ingame;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.BuildingComponent;
import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import de.uniks.stp25.settletp.controller.ingame.components.HudComponent;
import de.uniks.stp25.settletp.controller.ingame.components.PlayerComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.controller.ingame.components.TimeDiceComponent;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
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
    public VBox eventLogBox;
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

    /* -------------------- new geometry / binding service -------------------- */
    @Inject
    public de.uniks.stp25.settletp.services.BoardGeometryService geometryService;

    @Inject
    public ActiveGameCache activeGameCache;

    // Observable Sichten auf die Building-Liste – bereit für fxFor im FXML
    public FilteredList<Building> roads;
    public FilteredList<Building> vertices;

    // Keep track of instantiated components so we can remove/update efficiently
    private final Map<Building, RoadComponent> roadNodes = new java.util.HashMap<>();
    private final Map<Building, BuildingComponent> vertexNodes = new java.util.HashMap<>();

    @FXML
    public void initialize() {
        // Wird von der FXML-Loader-Logik aufgerufen, nachdem alle @FXML-Felder injiziert
        // und @Inject-Injektionen erfolgt sind.
        if (activeGameCache != null) {
            roads = new FilteredList<>(activeGameCache.getBuildings(),
                b -> b.type() == BuildingEnum.ROAD);
            vertices = new FilteredList<>(activeGameCache.getBuildings(),
                b -> b.type() != BuildingEnum.ROAD);

            // Bind listeners to (re)render components when lists change
            roads.addListener((javafx.collections.ListChangeListener<Building>) c -> updateRoadComponents());
            vertices.addListener((javafx.collections.ListChangeListener<Building>) c -> updateVertexComponents());
        }
    }

    private void updateRoadComponents() {
        // remove nodes that no longer exist
        roadNodes.keySet().removeIf(b -> {
            if (!roads.contains(b)) {
                RoadComponent rc = roadNodes.get(b);
                boardPane.getChildren().remove(rc);
                return true;
            }
            return false;
        });

        // add missing
        for (Building b : roads) {
            if (!roadNodes.containsKey(b)) {
                RoadComponent rc = roadProvider.get();
                rc.building = b;
                rc.render();
                roadNodes.put(b, rc);
                boardPane.getChildren().add(rc);
            }
        }
    }

    private void updateVertexComponents() {
        vertexNodes.keySet().removeIf(b -> {
            if (!vertices.contains(b)) {
                BuildingComponent bc = vertexNodes.get(b);
                boardPane.getChildren().remove(bc);
                return true;
            }
            return false;
        });

        for (Building b : vertices) {
            if (!vertexNodes.containsKey(b)) {
                BuildingComponent bc = buildingProvider.get();
                bc.building = b;
                bc.render();
                vertexNodes.put(b, bc);
                boardPane.getChildren().add(bc);
            }
        }
    }

    @Inject
    ActiveGameService activeGameService;

    private java.util.List<de.uniks.stp25.settletp.model.Tile> tiles;

    private PauseTransition resizeDebounce;

    private void updateHexSizeBinding() {
        if (geometryService == null) {
            return;
        }
        int radius = 2;
        int cols = radius * 2 + 1;
        int rows = cols;

        double maxHexSizeByWidth = boardPane.getWidth() / (Math.sqrt(3) * (cols - 0.5));
        double maxHexSizeByHeight = boardPane.getHeight() / (2 + 1.5 * (rows - 1));

        double hexSize = Math.min(maxHexSizeByWidth, maxHexSizeByHeight)
            * de.uniks.stp25.settletp.services.BoardGeometryService.SIZE_FACTOR;
        if (hexSize < 10) {
            hexSize = 10;
        }
        geometryService.hexSizeProperty().set(hexSize);
    }


    @Param("game")
    public Game game;

    ObservableList<Player> players = FXCollections.observableArrayList();

    @Inject
    App app;

    @Inject
    de.uniks.stp25.settletp.model.token.TokenProvider tokenProvider;

    @Inject
    public InGameController() {
    }

    private void setupBoardRendering() {
        resizeDebounce = new PauseTransition(Duration.millis(200));
        resizeDebounce.setOnFinished(evt -> {
            updateHexSizeBinding();
            renderBoard();
        });

        boardPane.widthProperty().addListener((obs, o, n) -> resizeDebounce.playFromStart());
        boardPane.heightProperty().addListener((obs, o, n) -> resizeDebounce.playFromStart());

        // initial compute
        updateHexSizeBinding();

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
                // Direkt neu rendern, sobald die Gebäude-Liste sich ändert (z.B. neue Straße)
                javafx.application.Platform.runLater(this::renderBoard);
            });

        if (activeGameCache.getMap().get() != null) {
            tiles = activeGameCache.getMap().get().tiles();
            renderBoard();
        }
    }

    @OnInit
    public void init() {
        //app.stage().setMaximized(true);
        //app.stage().setFullScreen(true);
        activeGameService.init();
        activeGameService.addDispatcher(this);
        // Refresh playersList, wenn User-Daten nachgeladen werden
        activeGameCache.getUsers().addListener(
            (javafx.collections.MapChangeListener<String, de.uniks.stp25.settletp.model.User>) change -> {
                if (playersList != null) {
                    javafx.application.Platform.runLater(playersList::refresh);
                }
            }
        );
        // TODO: Add players to set
        players = activeGameCache.getPlayers();
    }

    // Ensure boardPane is available (injected) before we register listeners

    @OnRender
    public void setupBoard() {
        setupBoardRendering();
    }

    @OnRender
    public void renderHud() {
        HudComponent hudComponent = hudComponentProvider.get();
        app.initAndRender(hudComponent, Map.of(
            "parent", fullScreenVbox,
            "parentOverlay", overlayPane
        ));
    }

    private void renderBoard() {
        if (tiles == null || boardPane.getWidth() <= 0 || boardPane.getHeight() <= 0) {
            return;
        }
        // Einheitlicher Weg: immer den optimierten Renderer verwenden. Dieser legt für alle
        // Kanten unsichtbare Road-Hitboxen an, sodass die bestehende Preview-Logik (enablePreview)
        // weiterhin funktioniert, egal ob eine Vorschau aktiv ist oder nicht.
        BoardRendererOptimized.renderBoard(
            boardPane,
            tiles,
            null,
            activeGameCache.getPlayers(),
            tileComponentProvider,
            buildingProvider,
            roadProvider,
            geometryService.hexSizeProperty().get()
        );

        // Aktualisiere Komponenten nach dem Tile-Render, sodass sie korrekte Z-Reihenfolge
        // besitzen.
        updateRoadComponents();
        updateVertexComponents();

        // Re-attach preview listeners because the renderer recreated the node instances and
        // therefore wiped previous interact handlers.
        if (roadPreviewActive) {
            activateRoadPreview();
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
    @OnEvent("founding-settlement-1")
    private void handleFoundingSettlement1(Map<String, Object> event) {
        currentFoundingAction = "founding-settlement-1";
        event.get("type"); // Just to ensure the event is processed
        // reset any previous previews so building preview starts fresh
        deactivateRoadPreview();
        deactivateSettlementPreview();
        activateSettlementPreview();
    }

    @OnEvent("founding-road-1")
    private void handleFoundingRoad() {
        currentFoundingAction = "founding-road-1";
        deactivateSettlementPreview();
        // reset previous road preview so it can be reactivated
        deactivateRoadPreview();
        activateRoadPreview();
    }

    @OnEvent("founding-settlement-2")
    private void handleFoundingSettlement2() {
        currentFoundingAction = "founding-settlement-2";
        deactivateRoadPreview();
        deactivateSettlementPreview();
        activateSettlementPreview();
    }

    @OnEvent("founding-road-2")
    private void handleFoundingRoad2() {
        currentFoundingAction = "founding-road-2";
        deactivateSettlementPreview();
        // reset previous road preview so it can be reactivated
        deactivateRoadPreview();
        activateRoadPreview();
    }

    @OnEvent("not-my-turn")
    private void handleNotMyTurn() {
        // TODO : Disable all buttons and interactions not supposed to be used while not my turn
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

                    // Optimistisch sofort anzeigen: konfigurieren als sichtbare Straße
                    // Zeige vorhandene Vorschau als permanente Straße
                    rc.setShowRoad(true);
                    rc.render();

                    // Die Straße ist jetzt dauerhaft platziert – die Hover‐Vorschau kann daher
                    // für dieses Element deaktiviert werden, um doppelte Linien und flackernde
                    // Effekte zu verhindern.
                    rc.disablePreview();

                    // Deaktivieren der übrigen Previews, damit keine weitere Straße gewählt werden
                    roadPreviewActive = false;
                    for (javafx.scene.Node n2 : boardPane.getChildren()) {
                        if (n2 instanceof RoadComponent rcOther && rcOther != rc) {
                            rcOther.disablePreview();
                        }
                    }



                    evt.consume();
                });
                enabled++;
            }
        }
        log.info("Preview", "Road preview enabled on {} hitboxes", enabled);
    }

    private void deactivateRoadPreview() {
        deactivateRoadPreview(true);
    }

    /**
     * Disables all road previews.
     *
     * @param rerender If {@code true}, the board is re-rendered afterwards to remove any remaining
     *                 preview outlines. Set to {@code false} when an optimistic road visualisation
     *                 was drawn so the board remains unchanged until the server update arrives.
     */
    private void deactivateRoadPreview(boolean rerender) {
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

        if (rerender) {
            // Trigger a rerender without the preview visuals so the board state is clean.
            renderBoard();
        }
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
                    log.info("Place", "Request settlement ({},{},{}) side {} action {}", x, y, z,
                        side, action);
                    activeGameService.createBuilding(action,
                        new CreateBuildingDto(x, y, z, side, BuildingEnum.SETTLEMENT));

                    /* -------------------------------------------------------------
                     * Optimistische Darstellung & Hover-Deaktivierung
                     * ----------------------------------------------------------- */

                    // 1) Vorschau für dieses Feld endgültig ausschalten, damit spätere Hover
                    //    nicht mehr die platzierte Siedlung verdecken.
                    bc.disablePreview();

                    // 2) Siedlung sofort sichtbar machen (tinted in Spielerfarbe) – so spart
                    //    man die Wartezeit bis zum Server-Update und vermeidet das scheinbare
                    //    „Verschwinden“ unmittelbar nach dem Klick.
                    double buildingBase = geometryService.hexSizeProperty().get() * 0.28;
                    bc.configureAsBuilding(BuildingType.SETTLEMENT, buildingBase, ownColor.get());
                    bc.toFront();

                    // 3) Alle übrigen Siedlungs-Previews deaktivieren, damit keine weiteren
                    //    Cursor-Hover mehr aktiv sind.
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
        // Nur rendern, wenn alle User-Daten für die Spieler geladen sind
        if (!players.stream().allMatch(p -> activeGameCache.getUsers().containsKey(p.userId()))) {
            log.info(
                "InGameController", "Waiting for user data: {}/{} geladen, überspringe Render.",
                activeGameCache.getUsers().size(), players.size()
            );
            return;
        }
        configureListView(
            app,
            playersList,
            players,
            player -> {
                var user = activeGameCache.getUsers().get(player.userId());
                if (user == null) {
                    return null;
                }
                return app.initAndRender(
                    playerComponentProvider.get(),
                    Map.of(
                        "player", player,
                        "user", user
                    )
                );
            },
            Comparator.comparing(player -> {
                var user = activeGameCache.getUsers().get(player.userId());
                String name = user != null ? user.name() : null;
                return name != null ? name : "";
            })
        );
    }
}