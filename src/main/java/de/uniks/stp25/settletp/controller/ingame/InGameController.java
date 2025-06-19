package de.uniks.stp25.settletp.controller.ingame;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.Constants;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.BuildingComponent;
import de.uniks.stp25.settletp.controller.ingame.components.EventMessageComponent;
import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import de.uniks.stp25.settletp.controller.ingame.components.HudComponent;
import de.uniks.stp25.settletp.controller.ingame.components.PlayerComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.controller.ingame.components.TimeDiceComponent;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexGridUtil;
import de.uniks.stp25.settletp.util.HexGridUtil.RoadKey;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.Point2D;
import javafx.geometry.VPos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;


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
    public ListView<Move> eventLogListView;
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
    public Provider<TimeDiceComponent> timeDiceComponentProvider;
    @Inject
    public Provider<EventMessageComponent> eventMessageComponentProvider;
    @Inject
    public Provider<RoadComponent> roadProvider;
    @Inject
    public Provider<BuildingComponent> buildingProvider;

    @Inject
    Subscriber subscriber;

    /* -------------------- Fulib FxFor support (legacy) -------------------- */
    // The dynamic FxFor bindings for board elements have been replaced by global component
    // instantiation based on the topology lists provided by ActiveGameCache.  The field remains so
    // the older code paths (e.g. fallback rendering) continue to compile but it is no longer used
    // in the regular workflow.
    @Inject
    @SuppressWarnings("unused")
    public org.fulib.fx.constructs.forloop.FxFor fxFor;

    /* -------------------- new geometry / binding service -------------------- */
    @Inject
    public BoardGeometryService geometryService;

    @Inject
    public ActiveGameCache activeGameCache;

    // Observable Sichten auf die Building-Liste – bereit für fxFor im FXML
    public FilteredList<Building> roads;
    public FilteredList<Building> vertices;

    // Keep track of instantiated components (one per *physical* edge / vertex for entire session)
    private final java.util.Map<String, RoadComponent> roadComponentsByKey = new java.util.HashMap<>();
    private final java.util.Map<String, BuildingComponent> vertexComponentsByKey = new java.util.HashMap<>();

    // The following maps are remnants of the previous per-Building renderer.  They are kept empty
    // and never populated so the legacy rendering code paths cannot be activated anymore.
    @Deprecated
    private final java.util.Map<Building, RoadComponent> roadNodes = new java.util.HashMap<>();
    @Deprecated
    private final java.util.Map<Building, BuildingComponent> vertexNodes = new java.util.HashMap<>();

    /**
     * Flag enabling the new canvas-based tile rendering. When set to {@code true} the controller no
     * longer creates individual {@link HexTileComponent} nodes for every tile but instead draws the
     * complete static board (hexagons + number tokens) onto a single
     * {@link javafx.scene.canvas.Canvas}. This reduces the total node count drastically which in
     * turn improves scene-graph and CSS performance.  Dynamic elements (roads, settlements, preview
     * hitboxes …) remain regular nodes so they stay interactive.
     */
    private static final boolean USE_CANVAS_TILES = true;

    private javafx.scene.canvas.Canvas boardCanvas; // created lazily once boardPane is ready


    // Temporary road hitboxes (cannot be merged easily because board has >1 representation per
    // physical edge). These are recreated when road preview is active.
    private final java.util.List<RoadComponent> roadPreviewHitboxes = new java.util.ArrayList<>();

    private javafx.beans.value.ChangeListener<Number> paneSizeListener;

    private double lastBoardPaneW = -1;
    private double lastBoardPaneH = -1;

    /* -------------------------------------------------------------------------
     *  Global component creation (no more FxFor)
     * ---------------------------------------------------------------------- */

    /**
     * Instantiates a {@link RoadComponent} for <em>every</em> physical road that exists on the
     * current map. Components are created exactly once and kept for the full duration of the game
     * session. Their visual state (road visible / hitbox only) is updated via listeners on the
     * ActiveGameCache building list.
     */
    private void createGlobalRoadComponents() {
        if (roadComponentsByKey.isEmpty()) {
            double hexSize = geometryService.hexSizeProperty().get();
            if (hexSize <= 0) {
                hexSize = 30;
            }
            double roadWidth = HexTileComponent.strokeWidth(hexSize);
            double roadLen = hexSize;

            for (de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk : activeGameCache.getRoadPositions()) {
                // ---------------------------------------------------------------------
                // DEBUG: limit road/hitbox generation to the central tile only
                // ---------------------------------------------------------------------

                String canonKey = canonicalRoadKey(rk);
                if (roadComponentsByKey.containsKey(canonKey)) {
                    continue;
                }

                RoadComponent rc = roadProvider.get();

                // Store cube coordinates + side so updateAllPositions can reposition via userData
                rc.setUserData(new int[]{rk.x(), rk.y(), rk.z(), rk.side()});

                int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.deduceEdgeIndex(
                    rk.side(), rk.x(), rk.y(), rk.z());
                double orientation = de.uniks.stp25.settletp.util.HexGridUtil.roadOrientationDeg(
                    edgeIdx);

                rc.setLength(roadLen);
                rc.setStrokeThickness(roadWidth);
                rc.setOrientationDeg(orientation);
                rc.showEmptyHitbox();

                // Re-render so DEV label picks up userData coordinates
                if (Constants.DEV_MODE) {
                    rc.setDevText(null); // triggers render()
                }

                roadComponentsByKey.put(canonKey, rc);
                rc.disableInteraction(); // start inert until preview activation
                boardPane.getChildren().add(rc);
            }

            // Positioning pass so newly added components are not stuck at (0,0)
            updateAllPositions();

            // Listen for building events to switch hitboxes to visible roads and vice versa
            activeGameCache.getBuildings().addListener(
                (javafx.collections.ListChangeListener<Building>) change -> updateRoadVisuals());

            // Initial visual update based on current game state
            updateRoadVisuals();
        }
    }

    /**
     * Updates each road component so it either shows the actual road (if built) or remains a plain
     * hitbox (if free).
     */
    private void updateRoadVisuals() {
        // Build map canonicalKey -> Building (if road present)
        java.util.Map<String, Building> placed = new java.util.HashMap<>();
        for (Building b : activeGameCache.getBuildings()) {
            if (b.type() != BuildingEnum.ROAD) {
                continue;
            }
            String key = ActiveGameCache.canonicalRoadKey(b);
            placed.put(key, b);
        }

        // Colour lookup for owners
        java.util.Map<String, javafx.scene.paint.Color> ownerColors = new java.util.HashMap<>();
        for (Player p : activeGameCache.getPlayers()) {
            if (p == null || p.userId() == null) {
                continue;
            }
            try {
                ownerColors.put(p.userId(), javafx.scene.paint.Color.web(
                    (p.color() == null || p.color().isBlank()) ? "#a0522d" : p.color()));
            } catch (IllegalArgumentException ex) {
                ownerColors.put(p.userId(), javafx.scene.paint.Color.SIENNA);
            }
        }

        // Collect keys of placeholders that already exist so we don't create duplicates.
        java.util.Set<String> existingPlaceholderKeys = new java.util.HashSet<>();
        for (RoadComponent rcExisting : roadPreviewHitboxes) {
            int[] ud = (int[]) rcExisting.getUserData();
            if (ud != null && ud.length >= 4) {
                existingPlaceholderKeys.add(ud[0] + "_" + ud[1] + "_" + ud[2] + "_" + ud[3]);
            }
        }

        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            hexSize = 30;
        }
        double roadWidth = HexTileComponent.strokeWidth(hexSize);
        double roadLen = hexSize;

        // Collect keys of already created placeholder hitboxes so duplicates are avoided.
        for (RoadComponent rcExisting : roadPreviewHitboxes) {
            int[] ud = (int[]) rcExisting.getUserData();
            if (ud != null && ud.length >= 4) {
                existingPlaceholderKeys.add(ud[0] + "_" + ud[1] + "_" + ud[2] + "_" + ud[3]);
            }
        }

        for (java.util.Map.Entry<String, RoadComponent> entry : roadComponentsByKey.entrySet()) {
            String key = entry.getKey();
            RoadComponent rc = entry.getValue();

            Building b = placed.get(key);
            if (b != null) {
                javafx.scene.paint.Color col = ownerColors.getOrDefault(b.owner(),
                    javafx.scene.paint.Color.SIENNA);
                rc.showBuilt(col);
                rc.disableInteraction();
            } else if (rc.isBuilt()) {
                rc.showEmptyHitbox();
                rc.disableInteraction();
            }
        }
    }

    /**
     * Creates {@link BuildingComponent} placeholders for every vertex of the board.
     */
    private void createGlobalVertexComponents() {
        if (!vertexComponentsByKey.isEmpty()) {
            return; // already initialised
        }

        log.debug("Init",
            "createGlobalVertexComponents – starting placeholder creation ({} vertices)",
            activeGameCache.getVertexPositions().size());

        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            hexSize = 30;
        }
        double baseSize = hexSize * 0.28;

        for (de.uniks.stp25.settletp.util.HexGridUtil.VertexKey vk : activeGameCache.getVertexPositions()) {
            String key = vk.x() + "," + vk.y() + "," + vk.z() + "|" + vk.side();
            if (vertexComponentsByKey.containsKey(key)) {
                continue;
            }

            BuildingComponent bc = buildingProvider.get();
            // Store userData first so dev label can access coordinates during render()
            bc.setUserData(new int[]{vk.x(), vk.y(), vk.z(), vk.side()});
            bc.setBaseSize(baseSize);
            bc.showEmptyHitbox();
            bc.disableInteraction();

            if (Constants.DEV_MODE) {
                bc.setDevText(null);
            }

            vertexComponentsByKey.put(key, bc);
            boardPane.getChildren().add(bc);

            if (Constants.DEV_MODE) {
                log.debug("Init", "Added vertex placeholder {} (cube {} {} {} side {})", key,
                    vk.x(),
                    vk.y(), vk.z(), vk.side());
            }
        }

        updateAllPositions();

        activeGameCache.getBuildings().addListener(
            (javafx.collections.ListChangeListener<Building>) change -> updateVertexVisuals());

        updateVertexVisuals();

        log.debug("Init", "createGlobalVertexComponents – completed, total placeholders: {}",
            vertexComponentsByKey.size());

        // ----------------------------------------------------------------------
        // Activate postponed settlement preview (if any)
        // ----------------------------------------------------------------------
        if (settlementPreviewPending) {
            settlementPreviewPending = false;
            activateSettlementPreview();
            // All preview state now lives directly on the global vertex components – nothing else
            // to clean up here.
        }
    }

    /**
     * Updates the appearance of every vertex placeholder depending on whether a settlement/city is
     * present at that position.
     */
    private void updateVertexVisuals() {
        log.debug("Render", "updateVertexVisuals invoked – total components {}",
            vertexComponentsByKey.size());

        // Build lookup map: canonical vertex key  ->  Building present at that vertex
        // The REST API can specify the same physical vertex via six different side values
        // (0,2,4,6,8,10) depending on which of the three adjacent tiles is used as reference.
        // Our pre-computed {@code vertexPositions} list, however, uses a canonical representation
        // that relies exclusively on the side values 0 and 6 so every physical vertex appears
        // exactly once.  To correlate placed buildings with their placeholder components, we need
        // to convert the API coordinate into this canonical form before performing the lookup.

        java.util.Map<String, Building> placed = new java.util.HashMap<>();
        for (Building b : activeGameCache.getBuildings()) {
            if (b.type() == BuildingEnum.ROAD) {
                continue; // roads handled separately
            }

            String key = canonicalVertexKey(b);
            placed.put(key, b);
        }

        // Owner colour lookup
        java.util.Map<String, javafx.scene.paint.Color> ownerColors = new java.util.HashMap<>();
        for (Player p : activeGameCache.getPlayers()) {
            if (p == null || p.userId() == null) {
                continue;
            }
            try {
                ownerColors.put(p.userId(), javafx.scene.paint.Color.web(
                    (p.color() == null || p.color().isBlank()) ? "#ff0000" : p.color()));
            } catch (IllegalArgumentException ex) {
                ownerColors.put(p.userId(), javafx.scene.paint.Color.RED);
            }
        }

        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            hexSize = 30;
        }
        double baseSize = hexSize * 0.28;

        for (java.util.Map.Entry<String, BuildingComponent> entry : vertexComponentsByKey.entrySet()) {
            String key = entry.getKey();
            BuildingComponent bc = entry.getValue();
            if (bc == null) {
                log.warn("Render", "Null BuildingComponent for key {} – skipped", key);
                continue;
            }
            Building b = placed.get(key);
            if (b == null) {
                // Decide dynamically, depending on current preview mode and rule validation.
                // Reset potential stale reference so upgrade preview logic relies on fresh data.
                bc.building = null;

                boolean foundingMode = currentFoundingAction != null &&
                    currentFoundingAction.startsWith("founding");

                boolean validForPreview = false;
                if (settlementPreviewActive) {
                    // Re-check the placement rules so vertices that became illegal (e.g. durch
                    // neue Nachbar-Siedlung) verlieren ihr Hover-Preview automatisch.
                    Object ud = bc.getUserData();
                    if (ud instanceof int[] data && data.length >= 4) {
                        try {
                            validForPreview = activeGameService.validateSettlementPlacement(
                                data[0], data[1], data[2], data[3], foundingMode);
                        } catch (Exception ex) {
                            log.warn("Preview", "Validation threw during updateVertexVisuals: {}",
                                ex.getMessage());
                        }
                    }
                }

                if (settlementPreviewActive && validForPreview) {
                    // Ensure preview + interaction active
                    bc.showPreview(settlementPreviewColor, BuildingType.SETTLEMENT);
                    bc.enableInteraction(evt -> {
                        int[] clickData = (int[]) bc.getUserData();
                        if (clickData == null || clickData.length < 4) {
                            return;
                        }
                        boolean stillValid = activeGameService.validateSettlementPlacement(
                            clickData[0], clickData[1], clickData[2], clickData[3], foundingMode);
                        if (!stillValid) {
                            evt.consume();
                            return;
                        }

                        String action = (currentFoundingAction != null) ? currentFoundingAction :
                            "founding-settlement-1";
                        log.info("Place",
                            "Request settlement ({},{},{}) side {} action {} (reapplied)",
                            clickData[0], clickData[1], clickData[2], clickData[3], action);
                        activeGameService.createBuilding(action,
                            new CreateBuildingDto(clickData[0], clickData[1], clickData[2],
                                clickData[3],
                                BuildingEnum.SETTLEMENT));

                        foundingOriginVertex = java.util.Arrays.copyOf(clickData, 4);
                        bc.disableInteraction();
                        bc.showEmptyHitbox();
                        deactivateSettlementPreview();
                        evt.consume();
                    });
                } else {
                    // Not valid – strip any lingering preview + interaction so hover is inactive.
                    if (bc.isInPreview()) {
                        bc.disablePreview();
                    }
                    bc.showEmptyHitbox();
                    bc.disableInteraction();
                }
            } else {
                // Store model reference so other features (e.g. city-upgrade preview) can
                // reliably determine which settlement is located at this placeholder.
                bc.building = b;

                de.uniks.stp25.settletp.model.enums.BuildingType bt =
                    (b.type() == BuildingEnum.CITY) ? BuildingType.CITY : BuildingType.SETTLEMENT;
                javafx.scene.paint.Color col = ownerColors.getOrDefault(b.owner(),
                    javafx.scene.paint.Color.GREY);
                bc.showBuilt(bt, col);
                bc.disableInteraction();
            }

            if (Constants.DEV_MODE) {
                log.debug("Render", "Vertex {} visualised as {} (preview={}, built={})", key,
                    (b == null ? "EMPTY" : b.type()), bc.isInPreview(), !bc.isEmpty());
            }
        }
    }

    /**
     * Helper that returns the canonical key for a road position so both ActiveGameCache and
     * InGameController use identical key strings.
     */
    private static String canonicalRoadKey(de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk) {
        return de.uniks.stp25.settletp.model.cache.ActiveGameCache.canonicalRoadKey(
            new de.uniks.stp25.settletp.model.Building(
                rk.x(), rk.y(), rk.z(), null, rk.side(), BuildingEnum.ROAD, null, null));
    }

    /**
     * Returns the canonical key for a vertex (building) so it matches the representation used in
     * {@link de.uniks.stp25.settletp.util.HexGridUtil.VertexKey}. A single physical vertex can be
     * referenced by six different API side values (0,2,4,6,8,10).  The board topology list uses
     * only sides 0 and 6 to describe vertices uniquely.  This helper therefore remaps the incoming
     * coordinate (x,y,z,side) to the equivalent canonical tuple where {@code side ∈ {0,6}} and the
     * {@code (x,y,z)} cube coordinate refers to the hex that owns that canonical side.
     */
    private static String canonicalVertexKey(Building b) {
        if (b == null) {
            return "";
        }

        int x = b.x();
        int z = b.z();
        int y = b.y();
        int side = b.side();

        // Helper to build key string
        java.util.function.IntFunction<String> keyWithSide = canonSide ->
            String.format("%d,%d,%d|%d", x, y, z, canonSide);

        switch (Math.floorMod(side, 12)) {
            case 0:
                return keyWithSide.apply(0);
            case 6:
                return keyWithSide.apply(6);

            case 2: { // upper-right corner → neighbour (q+1,r-1), side 6
                int nx = x + 1;
                int nz = z - 1;
                int ny = -nx - nz;
                return String.format("%d,%d,%d|6", nx, ny, nz);
            }
            case 4: { // lower-right corner → neighbour (q,r+1), side 0
                int nx = x;
                int nz = z + 1;
                int ny = -nx - nz;
                return String.format("%d,%d,%d|0", nx, ny, nz);
            }
            case 8: { // lower-left corner → neighbour (q-1,r+1), side 0
                int nx = x - 1;
                int nz = z + 1;
                int ny = -nx - nz;
                return String.format("%d,%d,%d|0", nx, ny, nz);
            }
            case 10: { // upper-left corner → neighbour (q,r-1), side 6
                int nx = x;
                int nz = z - 1;
                int ny = -nx - nz;
                return String.format("%d,%d,%d|6", nx, ny, nz);
            }
            default:
                // Fallback – should not occur but keeps behaviour stable if server sends odd side
                return String.format("%d,%d,%d|%d", x, y, z, side);
        }
    }

    @FXML
    public void initialize() {
        // ----------------------------------------------------------------------
        // Static board canvas (hex tiles + number chips)
        // ----------------------------------------------------------------------
        if (USE_CANVAS_TILES) {
            boardCanvas = new javafx.scene.canvas.Canvas();
            // Keep canvas at the back so dynamic nodes render on top
            boardPane.getChildren().add(0, boardCanvas);

            // Bind canvas size so it always matches boardPane
            boardCanvas.widthProperty().bind(boardPane.widthProperty());
            boardCanvas.heightProperty().bind(boardPane.heightProperty());
        }

        // Wird von der FXML-Loader-Logik aufgerufen, nachdem alle @FXML-Felder injiziert
        // und @Inject-Injektionen erfolgt sind.
        if (activeGameCache != null) {
            roads = new FilteredList<>(activeGameCache.getBuildings(),
                b -> b.type() == BuildingEnum.ROAD);
            vertices = new FilteredList<>(activeGameCache.getBuildings(),
                b -> b.type() != BuildingEnum.ROAD);

            // No additional per-Building listeners required – global component maps handle
            // appearance updates automatically via ActiveGameCache observers.

            // Tiles
            activeGameCache.getTiles().addListener(
                (javafx.collections.ListChangeListener<de.uniks.stp25.settletp.model.Tile>) c -> updateTileComponents());

            // Initial components: tiles manual
            updateTileComponents();

            // ---------------------------------------------------------------
            // Board topology readiness handling
            // ---------------------------------------------------------------
            // Instead of listening to the individual topology lists we now wait for the aggregated
            // boardReady flag so both vertices *and* roads are guaranteed to be present before we
            // create any hit-box components.

            activeGameCache.boardReadyProperty().addListener((obs, wasReady, isReady) -> {
                if (!wasReady && isReady) {
                    createGlobalRoadComponents();
                    createGlobalVertexComponents();

                    // If the user has already requested a settlement placement while the board
                    // was still loading we activate the preview now so the request is not lost.
                    if (settlementPreviewPending) {
                        settlementPreviewPending = false;
                        activateSettlementPreview();
                    }
                }
            });

            // Trigger once immediately in case the topology has already finished initialising
            if (activeGameCache.isBoardReady()) {
                createGlobalRoadComponents();
                createGlobalVertexComponents();
                if (settlementPreviewPending) {
                    settlementPreviewPending = false;
                    activateSettlementPreview();
                }
            }
        }

        // update when pane resized
        paneSizeListener = (obs, o, n) -> updateAllPositions();
        boardPane.widthProperty().addListener(paneSizeListener);
        boardPane.heightProperty().addListener(paneSizeListener);
    }

    // ---------------------------------------------------------------------------------
    // Legacy per-Building render paths removed – the board is now rendered exclusively via the
    // global component maps and the canvas-based tile renderer.
    // ---------------------------------------------------------------------------------

    /**
     * Empty stub kept so that rare code paths that still reference the former manual road update
     * method compile without changes. The legacy renderer has been fully removed, therefore this
     * method performs no action.
     */
    @Deprecated
    @SuppressWarnings("unused")
    private void updateRoadComponents() {
        // no-op (legacy renderer removed)
    }

    /**
     * Empty stub kept for backwards-compatibility. No legacy vertex updates are executed anymore.
     */
    @Deprecated
    @SuppressWarnings("unused")
    private void updateVertexComponents() {
        // no-op (legacy renderer removed)
    }

    /* ----------------------------- Tiles -------------------------------------- */
    private void updateTileComponents() {
        // With canvas-based tiles the only task here is to recalculate the layout of existing
        // components so they stay in sync with the board size.
        updateAllPositions();
    }

    private void updateAllPositions() {
        if (boardPane.getWidth() <= 0 || boardPane.getHeight() <= 0) {
            return;
        }

        // Alte externe Debug-Labels wurden vollständig entfernt; nichts mehr zu bereinigen.

        double hexSize = computeOptimalHexSize();
        geometryService.hexSizeProperty().set(hexSize);

        // calculate offset to center board
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (de.uniks.stp25.settletp.model.Tile t : activeGameCache.getTiles()) {
            javafx.geometry.Point2D pix = geometryService.geometryProperty().get().centre(
                new de.uniks.stp25.settletp.util.HexGridUtil.Axial(t.x(), t.z()));
            if (pix.getX() < minX) {
                minX = pix.getX();
            }
            if (pix.getY() < minY) {
                minY = pix.getY();
            }
            if (pix.getX() > maxX) {
                maxX = pix.getX();
            }
            if (pix.getY() > maxY) {
                maxY = pix.getY();
            }
        }
        double hexWidth = Math.sqrt(3) * hexSize;
        double boardPixelWidth = (maxX - minX) + hexWidth;
        double boardPixelHeight = (maxY - minY) + hexSize * 2;
        double offsetX = (boardPane.getWidth() - boardPixelWidth) / 2 - minX + hexWidth / 2;
        double offsetY = (boardPane.getHeight() - boardPixelHeight) / 2 - minY + hexSize;

        // ------------------------------------------------------------------
        // Canvas based tile rendering
        // ------------------------------------------------------------------
        if (USE_CANVAS_TILES) {
            drawTilesOnCanvas(hexSize, offsetX, offsetY);
        }

        // Die eigentlichen Hex-Knoten wurden vollständig durch Canvas-Rendering ersetzt –
        // es gibt daher keine Tile-Komponenten mehr zu positionieren.

        // position roads
        double roadWidth = de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent.strokeWidth(
            hexSize);
        double roadLen = hexSize;
        roadComponentsByKey.values().forEach(rc -> {
            int[] data = (int[]) rc.getUserData();
            if (data == null || data.length < 4) {
                return;
            }
            int x = data[0], y = data[1], z = data[2], side = data[3];

            RoadLayout lay = computeRoadLayout(x, y, z, side, hexSize, roadWidth);

            rc.setLength(roadLen);
            rc.setStrokeThickness(roadWidth);
            rc.setOrientationDeg(lay.orientationDeg());
            rc.setLayoutX(lay.centerX() + offsetX);
            rc.setLayoutY(lay.centerY() + offsetY);

            // Force a re-render so geometry changes (length, thickness, orientation) take effect
            // immediately. Without this explicit call the RoadComponent would keep its previous
            // cached visuals until another user interaction (e.g. preview activation) triggers a
            // render, leading to visibly outdated road lengths while the board is being resized.
            rc.render();
        });

        // position vertices
        double buildingBase = hexSize * 0.28;
        vertexComponentsByKey.values().forEach(bc -> {
            int[] ud = (int[]) bc.getUserData();
            if (ud == null || ud.length < 4) {
                return;
            }
            int x = ud[0], y = ud[1], z = ud[2], side = ud[3];

            de.uniks.stp25.settletp.util.HexGridUtil.Axial axial =
                new de.uniks.stp25.settletp.util.HexGridUtil.Axial(x, z);
            javafx.geometry.Point2D tileCenter = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
                axial, hexSize);
            int cornerIdx = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToCornerIndex(side);
            javafx.geometry.Point2D corner = de.uniks.stp25.settletp.util.HexGridUtil.getHexCorners(
                tileCenter, hexSize)[cornerIdx % 6];
            bc.setBaseSize(buildingBase);
            bc.setLayoutX(corner.getX() + offsetX);
            bc.setLayoutY(corner.getY() + offsetY);

            // Ensure the updated base size is reflected immediately in the visual representation
            // of the building / vertex hitbox.
            bc.render();
        });

        // Empty vertex placeholders were already repositioned as part of vertexComponentsByKey loop

        // Ensure built settlements/cities render above roads – bring vertex components forward
        vertexComponentsByKey.values().forEach(javafx.scene.Node::toFront);

        // Ausgeblendete globale Koordinaten-Labels (ehemaliger DEV-Modus) wurden dauerhaft
        // entfernt, um den Rendering-Pfad zu vereinfachen.
    }

    private double computeOptimalHexSize() {
        if (activeGameCache.getTiles().isEmpty()) {
            return geometryService.hexSizeProperty().get();
        }

        // compute min/max f and g for size=1
        double minF = Double.MAX_VALUE, maxF = -Double.MAX_VALUE;
        double minG = Double.MAX_VALUE, maxG = -Double.MAX_VALUE;
        for (de.uniks.stp25.settletp.model.Tile t : activeGameCache.getTiles()) {
            double f = de.uniks.stp25.settletp.util.HexGridUtil.SQRT3 * t.x() +
                (de.uniks.stp25.settletp.util.HexGridUtil.SQRT3 / 2) * t.z();
            double g = 1.5 * t.z();
            if (f < minF) {
                minF = f;
            }
            if (f > maxF) {
                maxF = f;
            }
            if (g < minG) {
                minG = g;
            }
            if (g > maxG) {
                maxG = g;
            }
        }
        double sqrt3 = Math.sqrt(3.0);
        double widthFactor = (maxF - minF) + sqrt3;
        double heightFactor = (maxG - minG) + 2.0;

        double availableW = boardPane.getWidth();
        double availableH = boardPane.getHeight();
        double scale = Math.min(availableW / widthFactor, availableH / heightFactor);
        // apply global factor
        scale *= de.uniks.stp25.settletp.services.BoardGeometryService.SIZE_FACTOR;
        return scale;
    }

    /* ---------------------------------------------------------------------
     *  Canvas-based tile drawing
     * ------------------------------------------------------------------ */

    private double lastCanvasHexSize = -1;
    private double lastCanvasOffsetX = Double.NaN;
    private double lastCanvasOffsetY = Double.NaN;

    // Lazy loaded tile textures
    private static final java.util.Map<de.uniks.stp25.settletp.model.enums.TileType, Image> TILE_TEXTURES =
        new java.util.EnumMap<>(de.uniks.stp25.settletp.model.enums.TileType.class);

    private static Image textureFor(de.uniks.stp25.settletp.model.enums.TileType type) {
        return TILE_TEXTURES.computeIfAbsent(type, t -> {
            String path = "/de/uniks/stp25/settletp/assets/map/tiles/" + t.getAssetFileName();
            java.io.InputStream in = InGameController.class.getResourceAsStream(path);
            if (in == null) {
                return null;
            }
            return new Image(in);
        });
    }

    private void drawTilesOnCanvas(double hexSize, double offsetX, double offsetY) {
        if (!USE_CANVAS_TILES || boardCanvas == null) {
            return;
        }

        // Only redraw when hex size changed or board offset changed (resize/zoom)
        if (hexSize == lastCanvasHexSize && offsetX == lastCanvasOffsetX
            && offsetY == lastCanvasOffsetY) {
            return;
        }

        lastCanvasHexSize = hexSize;
        lastCanvasOffsetX = offsetX;
        lastCanvasOffsetY = offsetY;

        javafx.scene.canvas.GraphicsContext gc = boardCanvas.getGraphicsContext2D();
        double cw = boardCanvas.getWidth();
        double ch = boardCanvas.getHeight();
        gc.clearRect(0, 0, cw, ch);

        double strokeWidth = HexTileComponent.strokeWidth(hexSize);
        gc.setLineWidth(strokeWidth);
        // Outline color (#354351)
        javafx.scene.paint.Color outlineCol = javafx.scene.paint.Color.web("#354351");
        gc.setStroke(outlineCol);

        for (Tile t : activeGameCache.getTiles()) {
            Point2D center = HexGridUtil.axialToPixel(
                new HexGridUtil.Axial(t.x(), t.z()), hexSize);

            // Screen coordinates
            double cx = center.getX() + offsetX;
            double cy = center.getY() + offsetY;

            // Hex corners in screen space
            javafx.geometry.Point2D[] corners = de.uniks.stp25.settletp.util.HexGridUtil.getHexCorners(
                new javafx.geometry.Point2D(cx, cy), hexSize);

            double[] xs = new double[6];
            double[] ys = new double[6];
            for (int i = 0; i < 6; i++) {
                xs[i] = corners[i].getX();
                ys[i] = corners[i].getY();
            }

            // Ensure tile border uses desired stroke and width even if previous operations changed them
            gc.setLineWidth(strokeWidth);
            gc.setStroke(outlineCol);

            // ---- draw textured fill --------------------------------------
            gc.save();
            gc.beginPath();
            gc.moveTo(xs[0], ys[0]);
            for (int i = 1; i < 6; i++) {
                gc.lineTo(xs[i], ys[i]);
            }
            gc.closePath();
            gc.clip();

            Image tex = textureFor(t.type());
            if (tex != null) {
                double imgW = tex.getWidth();
                double imgH = tex.getHeight();
                if (imgW > 0 && imgH > 0) {
                    double box = hexSize * 2;
                    double scale = Math.max(box / imgW, box / imgH);
                    double drawW = imgW * scale;
                    double drawH = imgH * scale;
                    double drawX = cx - drawW / 2;
                    double drawY = cy - drawH / 2;
                    gc.drawImage(tex, drawX, drawY, drawW, drawH);
                }
            }
            gc.restore();

            // stroke border
            gc.strokePolygon(xs, ys, 6);

            // Number token
            if (t.numberToken() > 0 && t.numberToken() != 7) {
                // Draw the number token value with white fill and a thin black outline so the
                // text remains legible on every texture.  Stroke width scales with the font size.

                // Font size scales with the size of the hexagon as before, however we switch from
                // the regular BOLD weight to EXTRA_BOLD to gain a little more thickness of the
                // glyphs themselves.  Together with the now slightly thicker stroke (below) this
                // improves readability, especially for the small "2" and "12" tokens that are
                // rendered with the smallest font size.

                double scale = calcNumber(t.numberToken()) * 0.6D * hexSize;
                // Verwende die stärkste im FontWeight-Enum verfügbare Gewichtung – BLACK – um die
                // Ziffern noch dicker zu zeichnen.  Damit werden die Glyphen nochmals ein gutes
                // Stück fetter als mit EXTRA_BOLD.
                gc.setFont(javafx.scene.text.Font.font("Orbitron", FontWeight.BLACK, scale));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.setTextBaseline(VPos.CENTER);

                /* -------------------------- Outline (gleichmäßig außen) --------------- */
                // Wir zeichnen die Kontur als mehrfach versetzte schwarze Schrift. Dadurch liegt
                // sie vollständig außerhalb der weißen Ziffer und besitzt rundherum die gleiche
                // visuelle Stärke.

                String numStr = String.valueOf(t.numberToken());

                double outlinePx = scale * 0.06; // gewünschte Dicke der Outline in Pixeln
                if (outlinePx < 0.8) {
                    outlinePx = 0.8;
                }

                gc.setFill(javafx.scene.paint.Color.BLACK);
                gc.setFont(javafx.scene.text.Font.font("Orbitron", FontWeight.BLACK, scale));

                // Uniformer Rand: Text in vielen Winkelrichtungen leicht versetzt zeichnen
                // (radiale Sampling-Methode).  Dadurch entstehen keine ausgeprägten „Zacken“ wie
                // bei der 8-Richtungs-Variante.

                for (int deg = 0; deg < 360; deg += 15) { // 24 Samples
                    double rad = Math.toRadians(deg);
                    double dx = Math.cos(rad) * outlinePx;
                    double dy = Math.sin(rad) * outlinePx;
                    gc.fillText(numStr, cx + dx, cy + dy);
                }

                /* -------------------------- Drop-Shadow ------------------------------- */
                DropShadow ds = new DropShadow();

                double dsRadius = scale * 0.22;
                if (dsRadius < 1.5) {
                    dsRadius = 1.5;
                }
                ds.setRadius(dsRadius);
                ds.setOffsetX(scale * 0.12);
                ds.setOffsetY(scale * 0.12);
                ds.setColor(Color.color(0, 0, 0, 1.0));
                ds.setBlurType(BlurType.GAUSSIAN);
                gc.setEffect(ds);

                /* -------------------------- Weißer Fülltext --------------------------- */
                gc.setFill(javafx.scene.paint.Color.WHITE);
                gc.setFont(javafx.scene.text.Font.font("Orbitron", FontWeight.BLACK, scale));
                gc.fillText(numStr, cx, cy);

                // Effekt und Strichbreite zurücksetzen
                gc.setEffect(null);
                gc.setLineWidth(1.0);
            }

            /* ----------------------------------------------------
             * Developer coordinate label (tile axial coordinates)
             * -------------------------------------------------- */
            if (Constants.DEV_MODE) {
                String label = String.format("T(%d,%d)", t.x(), t.z());
                gc.setFill(javafx.scene.paint.Color.WHITE);
                gc.setFont(new javafx.scene.text.Font(hexSize * 0.2));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.setTextBaseline(VPos.TOP);
                gc.fillText(label, cx, cy + hexSize * 0.2);
            }
        }
    }

    private static double calcNumber(int number) {
        double p = Math.min(number - 1, 13 - number) / 36.0;
        double pMin = 1.0 / 36.0;
        double pMax = 5.0 / 36.0;
        return 0.5 + (p - pMin) / (pMax - pMin) * 0.5;
    }

    @Inject
    ActiveGameService activeGameService;

    private java.util.List<de.uniks.stp25.settletp.model.Tile> tiles;

    private PauseTransition resizeDebounce;

    /* ------------------------------------------------ FxFor rendering for roads ------------------ */

    private void setupRoadFxFor() {
        if (fxFor == null || subscriber == null) {
            // injection failed, fall back to manual rendering (legacy path)
            updateRoadComponents();
            return;
        }

        // Clear any previously rendered road nodes from old bindings
        boardPane.getChildren().removeIf(node -> node instanceof RoadComponent);
        roadNodes.clear();

        // Helper: provider is already injected. Parameter map: pass the Building model instance so
        // that RoadComponent.building is automatically injected via @Param("building")
        java.util.Map<String, Object> paramBase = java.util.Collections.emptyMap();

        // Create FxFor binding – every Building in 'roads' list spawns a dedicated RoadComponent
        // which we then configure in the update-callback.
        try {
            io.reactivex.rxjava3.disposables.Disposable disposable = fxFor.of(
                boardPane,               // parent container
                roads,                    // observable list (FilteredList)
                roadProvider,             // component provider
                paramBase,                // additional params – none required (building injected)
                (node, building) -> updateRoadRendering((RoadComponent) node, building)
            ).disposable();

            subscriber.subscribe(disposable);
        } catch (Exception ex) {
            log.error("FxFor", "Failed to create road binding – falling back to manual render", ex);
            updateRoadComponents();
        }
    }

    /* ------------------------------------------------ FxFor rendering for vertices (settlements & cities) ----- */

    private void setupVertexFxFor() {
        if (fxFor == null || subscriber == null) {
            // Injection failed – fall back to legacy manual rendering to keep game playable.
            updateVertexComponents();
            return;
        }

        // Remove potential legacy-rendered nodes from previous sessions
        boardPane.getChildren().removeIf(node -> node instanceof BuildingComponent
            && ((BuildingComponent) node).getBuildingType()
            != de.uniks.stp25.settletp.model.enums.BuildingType.NONE);

        vertexNodes.clear();

        java.util.Map<String, Object> paramBase = java.util.Collections.emptyMap();

        try {
            io.reactivex.rxjava3.disposables.Disposable disposable = fxFor.of(
                boardPane,               // parent container
                vertices,                // observable list of non-road buildings
                buildingProvider,        // component provider
                paramBase,               // no extra params (building is injected automatically)
                (node, building) -> updateVertexRendering((BuildingComponent) node, building)
            ).disposable();

            subscriber.subscribe(disposable);
        } catch (Exception ex) {
            log.error("FxFor", "Failed to create vertex binding – falling back to manual render",
                ex);
            updateVertexComponents();
        }
    }

    /**
     * Configures appearance (shape, colour, visibility flags) of the supplied BuildingComponent so
     * it matches the current state of its underlying Building model instance.
     * <p>
     * Invoked automatically by the FxFor update-callback for every change in the vertices list.
     */
    private void updateVertexRendering(BuildingComponent bc, Building b) {
        if (bc == null || b == null) {
            return;
        }

        // Keep mapping for quick lookup during layout pass
        vertexNodes.put(b, bc);

        // Determine type (settlement or city)
        BuildingType bt =
            (b.type() == BuildingEnum.CITY) ? BuildingType.CITY : BuildingType.SETTLEMENT;

        // Owner → colour map (cached per call – negligible costs)
        java.util.Map<String, javafx.scene.paint.Color> ownerColors = new java.util.HashMap<>();
        for (Player p : activeGameCache.getPlayers()) {
            if (p == null || p.userId() == null) {
                continue;
            }
            try {
                ownerColors.put(p.userId(), javafx.scene.paint.Color.web(
                    (p.color() == null || p.color().isBlank()) ? "#ff0000" : p.color()));
            } catch (IllegalArgumentException ex) {
                ownerColors.put(p.userId(), javafx.scene.paint.Color.RED);
            }
        }

        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            hexSize = 30;
        }
        double buildingBase = hexSize * 0.28;

        javafx.scene.paint.Color col = ownerColors.getOrDefault(b.owner(),
            javafx.scene.paint.Color.GREY);

        bc.configureAsBuilding(bt, buildingBase, col);
        bc.toFront();

        // Initial positioning so the component is visible immediately. Full layout recalculated
        // by updateAllPositions() on resize as before.
        updateSingleVertexPosition(bc, b);

        // Remove any obsolete placeholder (preview) component that occupied the same vertex so it
        // no longer intercepts mouse events after the building has actually been placed.
        int keyX = b.x();
        int keyY = b.y();
        int keyZ = b.z();
        int keySide = b.side();

        for (BuildingComponent ph : vertexComponentsByKey.values()) {
            if (ph == null) {
                continue;
            }
            if (ph.getBuildingType() != BuildingType.NONE) {
                continue; // not a placeholder
            }
            Object ud = ph.getUserData();
            if (!(ud instanceof int[] arr) || arr.length < 4) {
                continue;
            }
            if (arr[0] == keyX && arr[1] == keyY && arr[2] == keyZ && arr[3] == keySide) {
                ph.setMouseTransparent(true);
                break;
            }
        }
    }

    private void updateSingleVertexPosition(BuildingComponent bc, Building b) {
        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            return;
        }

        // Compute board centering offsets (same logic as updateAllPositions)
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (de.uniks.stp25.settletp.model.Tile t : activeGameCache.getTiles()) {
            javafx.geometry.Point2D pix = geometryService.geometryProperty().get().centre(
                new de.uniks.stp25.settletp.util.HexGridUtil.Axial(t.x(), t.z()));
            if (pix.getX() < minX) {
                minX = pix.getX();
            }
            if (pix.getY() < minY) {
                minY = pix.getY();
            }
            if (pix.getX() > maxX) {
                maxX = pix.getX();
            }
            if (pix.getY() > maxY) {
                maxY = pix.getY();
            }
        }
        double hexWidth = Math.sqrt(3) * hexSize;
        double boardPixelWidth = (maxX - minX) + hexWidth;
        double boardPixelHeight = (maxY - minY) + hexSize * 2;
        double offsetX = (boardPane.getWidth() - boardPixelWidth) / 2 - minX + hexWidth / 2;
        double offsetY = (boardPane.getHeight() - boardPixelHeight) / 2 - minY + hexSize;

        // Position based on tile corner
        de.uniks.stp25.settletp.util.HexGridUtil.Axial axial =
            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(b.x(), b.z());
        javafx.geometry.Point2D tileCenter = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
            axial, hexSize);
        int cornerIdx = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToCornerIndex(b.side());
        javafx.geometry.Point2D corner = de.uniks.stp25.settletp.util.HexGridUtil.getHexCorners(
            tileCenter, hexSize)[cornerIdx % 6];

        bc.setBaseSize(hexSize * 0.28);
        bc.setLayoutX(corner.getX() + offsetX);
        bc.setLayoutY(corner.getY() + offsetY);
    }

    /**
     * Apply colour, length, orientation and z-order to the given RoadComponent so that appearance
     * matches game state. Invoked by the FxFor update callback for every list change.
     */
    private void updateRoadRendering(RoadComponent rc, Building b) {
        if (b == null || rc == null) {
            return;
        }

        // Link model ↔ component & store mapping for later position update
        rc.building = b;
        roadNodes.put(b, rc);

        // Determine player colour
        java.util.Map<String, javafx.scene.paint.Color> ownerColors = new java.util.HashMap<>();
        for (Player p : activeGameCache.getPlayers()) {
            if (p == null || p.userId() == null) {
                continue;
            }
            try {
                ownerColors.put(p.userId(), javafx.scene.paint.Color.web(
                    (p.color() == null || p.color().isBlank()) ? "#a0522d" : p.color()));
            } catch (IllegalArgumentException ex) {
                ownerColors.put(p.userId(), javafx.scene.paint.Color.SIENNA);
            }
        }

        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            hexSize = 30;
        }
        double roadLen = hexSize;
        double roadWidth = de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent.strokeWidth(
            hexSize);

        int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.deduceEdgeIndex(b.side(), b.x(),
            b.y(), b.z());
        double orientation = de.uniks.stp25.settletp.util.HexGridUtil.roadOrientationDeg(edgeIdx);

        javafx.scene.paint.Color col = ownerColors.getOrDefault(b.owner(),
            javafx.scene.paint.Color.SIENNA);

        // Configure appearance – leave Z-order untouched so roads stay beneath settlements.
        rc.configureAsRoad(roadLen, roadWidth, orientation, col);

        // ensure all vertex components remain above this newly updated/created road
        vertexComponentsByKey.values().forEach(javafx.scene.Node::toFront);

        // Initial positioning – will also be updated in updateAllPositions() on resize/zoom
        updateSingleRoadPosition(rc, b);
    }

    private void updateSingleRoadPosition(RoadComponent rc, Building b) {
        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            return;
        }
        double roadWidth = de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent.strokeWidth(
            hexSize);

        // board centering offsets (reuse computeOptimalHexSize logic via updateAllPositions)
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (de.uniks.stp25.settletp.model.Tile t : activeGameCache.getTiles()) {
            javafx.geometry.Point2D pix = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
                new de.uniks.stp25.settletp.util.HexGridUtil.Axial(t.x(), t.z()), hexSize);
            if (pix.getX() < minX) {
                minX = pix.getX();
            }
            if (pix.getY() < minY) {
                minY = pix.getY();
            }
            if (pix.getX() > maxX) {
                maxX = pix.getX();
            }
            if (pix.getY() > maxY) {
                maxY = pix.getY();
            }
        }
        double hexWidth = Math.sqrt(3) * hexSize;
        double boardPixelWidth = (maxX - minX) + hexWidth;
        double boardPixelHeight = (maxY - minY) + hexSize * 2;
        double offsetX = (boardPane.getWidth() - boardPixelWidth) / 2 - minX + hexWidth / 2;
        double offsetY = (boardPane.getHeight() - boardPixelHeight) / 2 - minY + hexSize;

        RoadLayout lay = computeRoadLayout(
            b.x(), b.y(), b.z(), b.side(), hexSize, roadWidth);

        rc.setLayoutX(lay.centerX() + offsetX);
        rc.setLayoutY(lay.centerY() + offsetY);
    }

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
    ObservableList<Map<String, String>> states = FXCollections.observableArrayList();
    Move move;

    @Inject
    App app;

    @Inject
    de.uniks.stp25.settletp.model.token.TokenProvider tokenProvider;

    @Inject
    public InGameController() {
    }

    private boolean boardRenderingSetupDone = false;

    private void setupBoardRendering() {
        if (boardRenderingSetupDone) {
            return; // prevent duplicate listener registration
        }
        boardRenderingSetupDone = true;

        // ---------------------------------------------------------------------
        // Ensure the surrounding layout does not re-calculate its sizing based on
        // dynamically added board children (e.g. the first placed settlement).
        //
        // Without this, every new "visible" node increases the preferred size of
        // the boardPane which is then taken into account by the parent VBox /
        // HBox during their next layout pass.  As a consequence the boardPane
        // becomes a few pixels wider, our width listener below fires and the
        // centering logic re-positions the whole canvas – the infamous
        // "board jumps after first settlement" effect.
        //
        // By explicitly fixing the preferred/min size to "0" (and keeping
        // maxSize unbounded) the Pane tells the layout algorithm that it is
        // happy to take whatever space it is given, independent from its
        // unmanaged children.  Consequently child bounds no longer influence
        // the surrounding layout and the canvas stays perfectly still.
        // ---------------------------------------------------------------------
        boardPane.setPrefSize(0, 0);
        boardPane.setMinSize(0, 0);
        boardPane.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        resizeDebounce = new PauseTransition(Duration.millis(200));
        resizeDebounce.setOnFinished(evt -> {
            updateHexSizeBinding();
            renderBoard();
        });

        // Trigger Re-Layout nur bei echten Größenänderungen (z.B. Fenster-Resize). Minimale
        // Schwankungen, die durch das Hinzufügen von Kindern entstehen, werden ignoriert, damit
        // das gesamte Board nach dem Platzieren einer Siedlung nicht jedes Mal neu zentriert wird.

        lastBoardPaneW = boardPane.getWidth();
        lastBoardPaneH = boardPane.getHeight();

        boardPane.widthProperty().addListener((obs, o, n) -> {
            double newW = n.doubleValue();
            if (Math.abs(newW - lastBoardPaneW) > 4) { // Threshold 4 px
                lastBoardPaneW = newW;
                resizeDebounce.playFromStart();
            }
        });

        boardPane.heightProperty().addListener((obs, o, n) -> {
            double newH = n.doubleValue();
            if (Math.abs(newH - lastBoardPaneH) > 4) { // Threshold 4 px
                lastBoardPaneH = newH;
                resizeDebounce.playFromStart();
            }
        });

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

    @OnRender(3)
    public void renderHud() {
        HudComponent hudComponent = hudComponentProvider.get();
        app.initAndRender(hudComponent, Map.of(
            "parent", fullScreenVbox,
            "parentOverlay", overlayPane,
            "inGameController", this
        ));
    }

    private void renderBoard() {
        if (tiles == null || boardPane.getWidth() <= 0 || boardPane.getHeight() <= 0) {
            return;
        }
        // Renderer entfällt – Komponenten werden über ObservableLists erzeugt.
        updateTileComponents();

        // Aktualisiere Vertex-Komponenten, damit neu gebaute Siedlungen / Städte sofort sichtbar
        // werden und Platzhalter ihre korrekte Visualisierung erhalten.
        updateVertexComponents();

        // Road-Komponenten werden bereits global erzeugt, benötigen nur Relayout in
        // updateAllPositions (wird indirekt durch updateTileComponents aufgerufen).

        // Re-attach preview listeners for an active road preview without re-activating it.
        if (roadPreviewActive) {
            reapplyRoadPreview();
        }

        // If a settlement preview is active we refresh the visuals so vertices that became free
        // or occupied in the meantime are updated accordingly. The preview colour itself is
        // reapplied in updateVertexVisuals().
        if (settlementPreviewActive && !roadPreviewActive) {
            updateVertexVisuals();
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
        log.info("Event", "Founding roll event received: {}", event1);
        activeGameService.rollDiceForFounding();
    }

    @OnEvent("founding-settlement-1")
    private void handleFoundingSettlement1(Map<String, Object> event) {
        currentFoundingAction = "founding-settlement-1";
        event.get("type"); // Just to ensure the event is processed
        // reset any previous previews so building preview starts fresh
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

        deactivateRoadPreview();
        deactivateSettlementPreview();
        deactivateCityPreview();
    }

    @OnEvent("eventlog-update")
    private void handleEventLogUpdate(Map<String, Object> event) {
        move = (Move) event.get("move");

        states.add(activeGameService.getGameStateLabel());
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
        turnLabel.setText(activeGameService.getGameStateLabel().get("name") + "'s Turn: "
            + "Founding First Outpost");
    }

    private void setFoundingRoad1Text() {
        turnLabel.setText(activeGameService.getGameStateLabel().get("name") + "'s Turn: "
            + "Founding First Hyperlane");
    }

    private void setFoundingSettlement2Text() {
        turnLabel.setText(activeGameService.getGameStateLabel().get("name") + "'s Turn: "
            + "Founding Second Outpost");
    }

    private void setFoundingRoad2Text() {
        turnLabel.setText(activeGameService.getGameStateLabel().get("name") + "'s Turn: "
            + "Founding Second Hyperlane");
    }

    private void setRollText() {
        turnLabel.setText(
            activeGameService.getGameStateLabel().get("name") + "'s Turn: " + "Rolling...");
    }

    private void setBuildText() {
        turnLabel.setText(
            activeGameService.getGameStateLabel().get("name") + "'s Turn: " + "Building...");
    }

    /* -------------------------- preview support --------------------------- */

    private boolean roadPreviewActive = false;
    private boolean settlementPreviewActive = false;
    /**
     * Set when the user triggers the settlement founding action <em>before</em> the map topology
     * (and thus the global vertex hitboxes) is ready.  The preview activation is postponed and
     * executed automatically once createGlobalVertexComponents() has finished creating the
     * placeholders.
     */
    private boolean settlementPreviewPending = false;

    private boolean cityPreviewActive = false;

    /* ------------------------------------------------ geometry helper ----------------------------- */

    /**
     * Immutable container with all layout parameters required to render a road or its hitbox.
     */
    private record RoadLayout(double centerX,
                              double centerY,
                              double orientationDeg,
                              double length,
                              double strokeWidth) {

    }

    /**
     * Calculates all geometric parameters (centre position and orientation) necessary to render a
     * road or its interactive hit-box on the board.
     * <p>
     * The calculation is intentionally kept straight-forward and relies exclusively on
     * HexGridUtil’s canonical helpers: •
     * {@link de.uniks.stp25.settletp.util.HexGridUtil#deduceEdgeIndex(int, int, int, int)} to
     * determine the unique edge of <em>this</em> tile that the REST-API side value refers to (no
     * manual coordinate manipulation required). •
     * {@link de.uniks.stp25.settletp.util.HexGridUtil#roadCenter(javafx.geometry.Point2D, double,
     * int, double)} and {@link de.uniks.stp25.settletp.util.HexGridUtil#roadOrientationDeg(int)} to
     * obtain the exact pixel position and rotation of that edge.
     * <p>
     * Previous versions applied additional shifts for side&nbsp;7 and&nbsp;11 to compensate for an
     * earlier edge-sharing heuristic.  Since the canonical {@code deduceEdgeIndex} already handles
     * the ambiguity between the two neighbouring tiles, these manual corrections are no longer
     * necessary and in fact caused a systematic off-by-one-tile error for roads of the affected
     * orientations.  Removing the extra offsets restores the correct placement on all 72 edges of
     * the standard Settlers board.
     */
    private RoadLayout computeRoadLayout(int cubeX,
        int cubeY,
        int cubeZ,
        int apiSide,
        double hexSize,
        double roadWidth) {

        // Determine the unique edge on the given tile that the API side refers to
        int edgeIdx = HexGridUtil.apiSideToEdgeIndex(apiSide);

        // Pixel position of the tile centre
        javafx.geometry.Point2D tileCenter = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(cubeX, cubeZ), hexSize);

        // Mid-point of the chosen edge
        javafx.geometry.Point2D edgeCenter = de.uniks.stp25.settletp.util.HexGridUtil.roadCenter(
            tileCenter, hexSize, edgeIdx, roadWidth);

        // No additional offset necessary – HexGridUtil.roadCenter already returns the exact centre
        // of every edge.  Additional shifts caused a visible displacement (one hex height) for
        // roads of orientation side 7 / side 11.

        double orientationDeg = de.uniks.stp25.settletp.util.HexGridUtil.roadOrientationDeg(
            edgeIdx);

        return new RoadLayout(edgeCenter.getX(), edgeCenter.getY(), orientationDeg, hexSize,
            roadWidth);
    }

    /**
     * The colour that should be used for the current road preview. Determined when the preview is
     * first activated and reused on every subsequent board re-render so the preview does not get
     * lost.
     */
    private Color roadPreviewColor = Color.LIGHTGRAY;

    private Color settlementPreviewColor = Color.LIGHTGRAY;

    /**
     * Holds the action string that must be sent to the server when the user confirms the currently
     * active preview (e.g. "founding-settlement-1", "founding-road-1", …). The value is set by the
     * corresponding @OnEvent handler right before the preview gets activated so the interaction
     * handler of every temporary hitbox can reference it when the user clicks.
     */
    private String currentFoundingAction = null;

    /**
     * Backwards-compatibility overload without parameters. Delegates to
     * {@link #activateRoadPreview(java.util.function.Predicate, String)} with {@code null}
     * arguments so existing call sites keep compiling.
     */
    public void activateRoadPreview() {
        activateRoadPreview(null, null);
    }

    /**
     * Holds the cube coordinates + side (int[4]) of the settlement that was just placed during the
     * founding phase.  Used to restrict the subsequent road preview to the three edges incident to
     * this particular vertex.
     */
    private int[] foundingOriginVertex = null;

    /**
     * Activates the road preview on every edge placeholder that matches the supplied
     * {@code placementPredicate}.  If the predicate is {@code null} the controller falls back to
     * the internal validation using
     * {@link de.uniks.stp25.settletp.services.ActiveGameService#validateRoadPlacement(int, int,
     * int, int, de.uniks.stp25.settletp.model.enums.BuildingEnum)}. The {@code action} string is
     * forwarded to the backend when the player actually places the road.
     *
     * @param placementPredicate Optional predicate that receives the int[4] cube coordinate (x, y,
     *                           z, side) of a road and returns {@code true} if the preview should
     *                           be enabled for that road.
     * @param action             Action string that should be sent to the backend once a road is
     *                           placed.  May be {@code null} to trigger the legacy founding action
     *                           fallback.
     */
    public void activateRoadPreview(java.util.function.Predicate<int[]> placementPredicate,
        String action) {
        if (roadPreviewActive) {
            throw new IllegalStateException(
                "Road preview is already active – deactivate before reactivating.");
        }
        // Ensure other previews are disabled
        if (cityPreviewActive) {
            deactivateCityPreview();
        }
        // Determine whether we are in founding phase (action string present) to apply different
        // validation rules later on (roads can always be placed during founding).
        boolean foundingMode;
        if (action != null) {
            foundingMode = action.startsWith("founding");
        } else {
            foundingMode =
                currentFoundingAction != null && currentFoundingAction.startsWith("founding");
        }

        roadPreviewActive = true;
        if (settlementPreviewActive) {
            deactivateSettlementPreview();
        }
        // Determine current player's chosen colour so previews match the final road colour.
        AtomicReference<Color> playerColorRef = new AtomicReference<>(Color.LIGHTGREEN);
        if (tokenProvider != null && tokenProvider.getCurrentUser() != null) {
            String myId = tokenProvider.getCurrentUser()._id();
            activeGameCache.getPlayers().stream()
                .filter(p -> myId.equals(p.userId()))
                .findFirst()
                .ifPresent(p -> {
                    try {
                        playerColorRef.set(Color.web(
                            (p.color() == null || p.color().isBlank()) ? "#00ff00" : p.color()));
                    } catch (IllegalArgumentException ignored) {
                    }
                });
        }

        Color playerColor = playerColorRef.get();
        this.roadPreviewColor = playerColor; // remember for potential re-activation
        boolean externalPredicate = placementPredicate != null;

        //------------------------------------------------------------------
        // Determine allowed road set during founding (only the 3 incident
        // edges to the just placed settlement). For regular turns this set
        // stays null so all roads pass this filter.
        //------------------------------------------------------------------

        java.util.Set<String> foundingAllowed = null;
        if (foundingMode && foundingOriginVertex != null) {

            int fx = foundingOriginVertex[0];
            int fz = foundingOriginVertex[2];
            int fside = foundingOriginVertex[3];

            int vSide = Math.floorMod(fside, 12);
            int vx = fx;
            int vz = fz;
            switch (vSide) {
                case 2 -> {
                    vx = fx + 1;
                    vz = fz - 1;
                    vSide = 6;
                }
                case 4 -> {
                    vz = fz + 1;
                    vSide = 0;
                }
                case 8 -> {
                    vx = fx - 1;
                    vz = fz + 1;
                    vSide = 0;
                }
                case 10 -> {
                    vz = fz - 1;
                    vSide = 6;
                }
            }

            java.util.List<HexGridUtil.RoadKey> incident =
                HexGridUtil.enumerateRoadsAtVertex(vx, vz, vSide);

            foundingAllowed = new HashSet<>();
            for (RoadKey rk : incident) {
                String key = ActiveGameCache.canonicalRoadKey(
                    new Building(rk.x(), rk.y(), rk.z(), null,
                        rk.side(), BuildingEnum.ROAD, null, null));
                foundingAllowed.add(key);
            }
        }

        int enabled = 0;
        // Determine founding-filter set similar to activateRoadPreview (if still relevant)
        if (foundingMode && foundingOriginVertex != null) {
            int fx = foundingOriginVertex[0];
            int fz = foundingOriginVertex[2];
            int fside = foundingOriginVertex[3];

            int vSide = Math.floorMod(fside, 12);
            int vx = fx;
            int vz = fz;
            switch (vSide) {
                case 2 -> {
                    vx = fx + 1;
                    vz = fz - 1;
                    vSide = 6;
                }
                case 4 -> {
                    vz = fz + 1;
                    vSide = 0;
                }
                case 8 -> {
                    vx = fx - 1;
                    vz = fz + 1;
                    vSide = 0;
                }
                case 10 -> {
                    vz = fz - 1;
                    vSide = 6;
                }
            }

            java.util.List<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey> inc =
                de.uniks.stp25.settletp.util.HexGridUtil.enumerateRoadsAtVertex(vx, vz, vSide);
            foundingAllowed = new java.util.HashSet<>();
            for (de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk : inc) {
                foundingAllowed.add(
                    de.uniks.stp25.settletp.model.cache.ActiveGameCache.canonicalRoadKey(
                        new de.uniks.stp25.settletp.model.Building(rk.x(), rk.y(), rk.z(), null,
                            rk.side(), BuildingEnum.ROAD, null, null)));
            }
        }

        for (RoadComponent rc : roadComponentsByKey.values()) {
            if (!rc.isEmpty()) {
                continue; // already built – skip
            }

            int[] data = (int[]) rc.getUserData();
            if (data == null || data.length < 4) {
                continue; // insufficient coordinate data – skip
            }

            // If founding allowed set defined, skip roads not in it
            if (foundingAllowed != null) {
                String key = de.uniks.stp25.settletp.model.cache.ActiveGameCache.canonicalRoadKey(
                    new de.uniks.stp25.settletp.model.Building(data[0], data[1], data[2], null,
                        data[3], BuildingEnum.ROAD, null, null));
                if (!foundingAllowed.contains(key)) {
                    continue;
                }
            }

            // Validate placement with provided predicate or fallback logic
            boolean valid;
            if (externalPredicate) {
                try {
                    valid = placementPredicate.test(data);
                } catch (Exception ex) {
                    log.warn("Preview", "External predicate threw: {}", ex.getMessage());
                    valid = false;
                }
            } else {
                try {
                    valid = activeGameService.validateRoadPlacement(
                        data[0], data[1], data[2], data[3], BuildingEnum.ROAD);
                } catch (Exception ex) {
                    log.warn("Preview", "Road validation threw: {}", ex.getMessage());
                    valid = false;
                }
            }

            if (!valid) {
                // Don't enable preview on invalid positions
                if (Constants.DEV_MODE) {
                    log.debug("Preview",
                        "Road position ({},{},{}) side {} filtered out by validation",
                        data[0], data[1], data[2], data[3]);
                }
                continue;
            }

            log.info("Preview", "Activating road preview for ({},{},{}) side {}", data[0],
                data[1], data[2], data[3]);
            rc.showPreview(playerColor);
            rc.enableInteraction(evt -> {
                int[] clickData = (int[]) rc.getUserData();
                if (clickData == null || clickData.length < 4) {
                    return;
                }
                String act = (action != null) ? action :
                    (currentFoundingAction != null ? currentFoundingAction : "founding-road-1");

                log.info("REST", "Sending road createBuilding ({},{},{}) side {} action {}",
                    clickData[0], clickData[1], clickData[2], clickData[3], act);

                activeGameService.createBuilding(act,
                    new CreateBuildingDto(clickData[0], clickData[1], clickData[2], clickData[3],
                        BuildingEnum.ROAD));

                rc.disableInteraction();
                rc.showEmptyHitbox();
                deactivateRoadPreview();
                // founding road placed – reset stored origin vertex
                foundingOriginVertex = null;
                evt.consume();
            });
            enabled++;
        }

        log.info("Preview", "Road preview enabled on {} valid hitboxes", enabled);
    }

    /**
     * Re-attaches hover handlers and preview colouring for all existing road hitboxes when a board
     * re-render has recreated the Node instances.  Does nothing if der Previewmodus nicht aktiv
     * ist.
     */
    private void reapplyRoadPreview() {
        if (!roadPreviewActive) {
            return;
        }

        // Limit preview to three incident roads during founding phase
        java.util.Set<String> foundingAllowed = null;
        boolean foundingMode =
            currentFoundingAction != null && currentFoundingAction.startsWith("founding");
        if (foundingMode && foundingOriginVertex != null) {
            int fx = foundingOriginVertex[0];
            int fz = foundingOriginVertex[2];
            int fside = foundingOriginVertex[3];

            int vSide = Math.floorMod(fside, 12);
            int vx = fx;
            int vz = fz;
            switch (vSide) {
                case 2 -> {
                    vx = fx + 1;
                    vz = fz - 1;
                    vSide = 6;
                }
                case 4 -> {
                    vz = fz + 1;
                    vSide = 0;
                }
                case 8 -> {
                    vx = fx - 1;
                    vz = fz + 1;
                    vSide = 0;
                }
                case 10 -> {
                    vz = fz - 1;
                    vSide = 6;
                }
            }

            java.util.List<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey> inc =
                de.uniks.stp25.settletp.util.HexGridUtil.enumerateRoadsAtVertex(vx, vz, vSide);
            foundingAllowed = new java.util.HashSet<>();
            for (de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk : inc) {
                String key = de.uniks.stp25.settletp.model.cache.ActiveGameCache.canonicalRoadKey(
                    new de.uniks.stp25.settletp.model.Building(rk.x(), rk.y(), rk.z(), null,
                        rk.side(), BuildingEnum.ROAD, null, null));
                foundingAllowed.add(key);
            }
        }

        for (RoadComponent rc : roadComponentsByKey.values()) {
            if (!roadPreviewActive || !rc.isEmpty()) {
                continue;
            }

            int[] data = (int[]) rc.getUserData();
            if (data == null || data.length < 4) {
                continue;
            }

            // Apply founding filter
            if (foundingAllowed != null) {
                String key = de.uniks.stp25.settletp.model.cache.ActiveGameCache.canonicalRoadKey(
                    new de.uniks.stp25.settletp.model.Building(data[0], data[1], data[2], null,
                        data[3], BuildingEnum.ROAD, null, null));
                if (!foundingAllowed.contains(key)) {
                    rc.disablePreview();
                    continue;
                }
            }

            boolean valid;
            try {
                valid = activeGameService.validateRoadPlacement(
                    data[0], data[1], data[2], data[3], BuildingEnum.ROAD);
            } catch (Exception ex) {
                log.warn("Preview", "Road validation threw during reapply: {}", ex.getMessage());
                valid = false;
            }

            if (valid) {
                log.info("Preview", "Reapply road preview for ({},{},{}) side {}", data[0],
                    data[1], data[2], data[3]);
                rc.showPreview(roadPreviewColor);
            } else {
                rc.disablePreview();
            }
        }
    }

    public void deactivateRoadPreview() {
        if (!roadPreviewActive) {
            return;
        }
        roadPreviewActive = false;

        for (RoadComponent rc : roadComponentsByKey.values()) {
            if (rc.isInPreview()) {
                rc.disablePreview();
                rc.showEmptyHitbox();
                rc.disableInteraction();
            }
        }

        log.info("Preview", "Road preview disabled");
        // No need to rerender – components already updated.
    }

    /**
     * Activates the settlement preview on every vertex placeholder that matches the supplied
     * {@code placementPredicate}.  If the predicate is {@code null} the default validation logic
     * ({@link de.uniks.stp25.settletp.services.ActiveGameService#validateSettlementPlacement(int,
     * int, int, int, boolean)}) is used instead – thereby preserving the existing behaviour.  The
     * {@code action} string is forwarded to
     * {@link de.uniks.stp25.settletp.services.ActiveGameService#createBuilding(String,
     * de.uniks.stp25.settletp.model.dto.CreateBuildingDto)} once the user confirms the placement.
     * <p>
     * The original no-argument variant of this method is kept for backwards compatibility and
     * delegates to this overload with {@code null} arguments.
     *
     * @param placementPredicate Optional predicate that decides whether a settlement can be placed
     *                           at the vertex specified by the int[4] cube coordinate (x, y, z,
     *                           side).  Returning {@code true} enables the preview on that vertex;
     *                           returning {@code false} suppresses it.
     * @param action             Action string that should be sent to the backend when the user
     *                           finally places the settlement.  May be {@code null} to fall back to
     *                           the legacy founding action handling.
     */
    public void activateSettlementPreview(java.util.function.Predicate<int[]> placementPredicate,
        String action) {
        if (settlementPreviewActive) {
            throw new IllegalStateException(
                "Settlement preview is already active – deactivate before reactivating.");
        }

        // Fallback to previous overload behaviour when no predicate is supplied so existing call
        // sites keep working unchanged.
        boolean externalPredicate = placementPredicate != null;

        /*
         * Activate preview only when the board topology is ready and the global vertex placeholders
         * exist.  If they are not yet created – typically because the map has not finished
         * loading – we postpone the activation until createGlobalVertexComponents() completes.
         */
        settlementPreviewActive = true;
        if (cityPreviewActive) {
            deactivateCityPreview();
        }
        if (roadPreviewActive) {
            deactivateRoadPreview();
        }

        // Determine player's colour for preview tint
        java.util.concurrent.atomic.AtomicReference<javafx.scene.paint.Color> playerColorRef =
            new java.util.concurrent.atomic.AtomicReference<>(javafx.scene.paint.Color.LIGHTGREEN);
        if (tokenProvider != null && tokenProvider.getCurrentUser() != null) {
            String myId = tokenProvider.getCurrentUser()._id();
            activeGameCache.getPlayers().stream()
                .filter(p -> myId.equals(p.userId()))
                .findFirst()
                .ifPresent(p -> {
                    try {
                        playerColorRef.set(javafx.scene.paint.Color.web(
                            (p.color() == null || p.color().isBlank()) ? "#00ff00" : p.color()));
                    } catch (IllegalArgumentException ignored) {
                    }
                });
        }

        javafx.scene.paint.Color playerColor = playerColorRef.get();
        this.settlementPreviewColor = playerColor;

        // foundingMode still needed for default predicate behaviour and for later road preview
        boolean foundingMode = currentFoundingAction != null &&
            currentFoundingAction.startsWith("founding");

        int enabled = 0;
        for (BuildingComponent bc : vertexComponentsByKey.values()) {
            if (!bc.isEmpty()) {
                continue; // already built
            }

            int[] data = (int[]) bc.getUserData();
            if (data == null || data.length < 4) {
                continue;
            }

            // ------------------------------------------------------------
            // Validate whether preview should be enabled on this vertex
            // ------------------------------------------------------------

            boolean valid;
            if (externalPredicate) {
                try {
                    valid = placementPredicate.test(data);
                } catch (Exception ex) {
                    log.warn("Preview", "External predicate threw: {}", ex.getMessage());
                    valid = false;
                }
            } else {
                // Fallback to old validation logic
                try {
                    valid = activeGameService.validateSettlementPlacement(
                        data[0], data[1], data[2], data[3], foundingMode);
                } catch (Exception ex) {
                    log.warn("Preview", "Settlement validation threw: {}", ex.getMessage());
                    valid = false;
                }
            }

            if (!valid) {
                if (Constants.DEV_MODE) {
                    log.debug("Preview", "Vertex ({},{},{}) side {} filtered out by validation",
                        data[0], data[1], data[2], data[3]);
                }
                continue;
            }

            // Predicate that re-validates the vertex on every hover event so previews vanish once
            // the placement becomes illegal after the fact (e.g. neighbouring settlement built).
            final int vx = data[0];
            final int vy = data[1];
            final int vz = data[2];
            final int vSide = data[3];

            java.util.function.Predicate<de.uniks.stp25.settletp.model.Building> hoverPredicate;
            if (externalPredicate) {
                hoverPredicate = ignored -> placementPredicate.test(data);
            } else {
                hoverPredicate = ignored -> activeGameService.validateSettlementPlacement(
                    vx, vy, vz, vSide, foundingMode);
            }

            bc.enablePreview(playerColor, BuildingType.SETTLEMENT, hoverPredicate);

            // Click handler
            bc.enableInteraction(evt -> {
                int[] clickData = (int[]) bc.getUserData();
                if (clickData == null || clickData.length < 4) {
                    return;
                }

                boolean stillValid;
                if (externalPredicate) {
                    stillValid = placementPredicate.test(clickData);
                } else {
                    stillValid = activeGameService.validateSettlementPlacement(
                        clickData[0], clickData[1], clickData[2], clickData[3], foundingMode);
                }

                if (!stillValid) {
                    log.info("Place",
                        "Ignoring click – placement at ({},{},{}) side {} no longer valid",
                        clickData[0], clickData[1], clickData[2], clickData[3]);
                    evt.consume();
                    return;
                }

                String act = (action != null) ? action :
                    (currentFoundingAction != null ? currentFoundingAction :
                        "founding-settlement-1");

                log.info("Place", "Request settlement ({},{},{}) side {} action {}", clickData[0],
                    clickData[1], clickData[2], clickData[3], act);

                activeGameService.createBuilding(act,
                    new CreateBuildingDto(clickData[0], clickData[1], clickData[2], clickData[3],
                        BuildingEnum.SETTLEMENT));

                foundingOriginVertex = java.util.Arrays.copyOf(clickData, 4);
                bc.disableInteraction();
                bc.showEmptyHitbox();
                deactivateSettlementPreview();
                evt.consume();
            });

            enabled++;
        }

        log.info("Preview", "Settlement preview enabled on {} valid hitboxes", enabled);
    }

    /**
     * Backwards-compatibility helper – delegates to the overload that accepts the predicate and
     * action parameters with {@code null} values so existing call sites keep compiling unchanged.
     */
    public void activateSettlementPreview() {

        activateSettlementPreview(null, null);
    }

    public void deactivateSettlementPreview() {
        if (!settlementPreviewActive) {
            // even if not yet active, cancel any pending activation request
            settlementPreviewPending = false;
            return;
        }
        settlementPreviewActive = false;
        log.debug("Preview", "deactivateSettlementPreview – resetting all vertex components");
        for (BuildingComponent bc : vertexComponentsByKey.values()) {
            if (bc.isInPreview()) {
                bc.disablePreview();
                bc.showEmptyHitbox();
                bc.disableInteraction();
                if (Constants.DEV_MODE) {
                    log.debug("Preview", "Cleared preview on vertex {}", bc);
                }
            }
        }

        log.info("Preview", "Settlement preview disabled");
    }

    /* --------------------------------------------------------------------------
     *  City upgrade preview (upgrade settlement -> city)
     * ----------------------------------------------------------------------- */

    public void activateCityPreview() {
        if (cityPreviewActive) {
            throw new IllegalStateException(
                "City preview is already active – deactivate before reactivating.");
        }

        // Disable other previews to avoid mixed interaction states
        if (roadPreviewActive) {
            deactivateRoadPreview();
        }
        if (settlementPreviewActive) {
            deactivateSettlementPreview();
        }

        Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
        if (currentPlayer == null) {
            log.warn("Preview", "Cannot activate city preview – current player is null");
            return;
        }

        int remainingCities = currentPlayer.remainingBuildings()
            .getOrDefault(BuildingEnum.CITY, 0);
        if (remainingCities <= 0) {
            log.info("Preview", "Player has no remaining starbases – suppress city preview");
            return;
        }

        // Determine colour for preview tint
        Color playerColor = Color.LIGHTGRAY;
        try {
            if (currentPlayer.color() != null && !currentPlayer.color().isBlank()) {
                playerColor = Color.web(currentPlayer.color());
            }
        } catch (IllegalArgumentException ignored) {
        }

        String myUserId = currentPlayer.userId();

        int enabled = 0;

        for (BuildingComponent bc : vertexComponentsByKey.values()) {
            // Only consider vertices that already have one of *my* settlements
            if (bc.isEmpty() || bc.building == null) {
                continue;
            }

            de.uniks.stp25.settletp.model.Building b = bc.building;
            if (b.type() != BuildingEnum.SETTLEMENT) {
                continue; // already city or road etc.
            }
            if (!myUserId.equals(b.owner())) {
                continue; // not my settlement
            }

            // Enable preview that shows a city in player's colour
            // Predicate ensures settlement still exists and is owned by the player
            final String buildingId = b._id();
            java.util.function.Predicate<de.uniks.stp25.settletp.model.Building> pred = ignored -> {
                return activeGameCache.getBuildings().stream().anyMatch(bb ->
                    bb._id().equals(buildingId) && bb.type() == BuildingEnum.SETTLEMENT &&
                        myUserId.equals(bb.owner()));
            };

            bc.enablePreview(playerColor, BuildingType.CITY, pred);

            bc.enableInteraction(evt -> {
                de.uniks.stp25.settletp.model.Building cur = bc.building;
                if (cur == null) {
                    return; // should never happen
                }

                // Revalidate – ensure settlement still present and owned
                boolean stillValid = activeGameCache.getBuildings().stream().anyMatch(
                    bb -> bb._id().equals(cur._id()) && bb.type() == BuildingEnum.SETTLEMENT &&
                        myUserId.equals(bb.owner()));

                if (!stillValid) {
                    log.info("Preview",
                        "Ignoring click – settlement no longer valid for upgrade");
                    evt.consume();
                    return;
                }

                // Send upgrade request (server interprets as create city on same vertex)
                activeGameService.createBuilding(
                    "build",
                    new CreateBuildingDto(cur.x(), cur.y(), cur.z(), cur.side(),
                        BuildingEnum.CITY)
                );

                // Optimistically remove the old settlement so the board does
                // not render duplicate figures while waiting for the server
                // confirmation.
                activeGameCache.getBuildings().remove(cur);

                // Optimistically update UI: disable interaction, reset preview
                bc.disableInteraction();
                deactivateCityPreview();
                evt.consume();
            });

            enabled++;
        }

        if (enabled == 0) {
            log.info("Preview", "No eligible settlements for city upgrade – preview not shown");
            return;
        }

        cityPreviewActive = true;
        log.info("Preview", "City preview enabled on {} settlements", enabled);
    }

    public void deactivateCityPreview() {
        if (!cityPreviewActive) {
            return;
        }
        cityPreviewActive = false;

        for (BuildingComponent bc : vertexComponentsByKey.values()) {
            if (bc.isInPreview()) {
                bc.disablePreview();
                bc.disableInteraction();
            }
        }

        log.info("Preview", "City preview disabled");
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
            players.filtered(
                p -> !p.userId().equals(activeGameCache.getCurrentPlayerProperty().get().userId())),
            player -> {
                var user = activeGameCache.getUsers().get(player.userId());
                if (user == null) {
                    log.warn("InGameController", "User for player {} is null, skipping render.",
                        player.userId());
                    // fill with placeholder User until actual user is loaded
                    user = new User(player.userId(), "", "online", "", "", null);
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

    @OnRender(1)
    public void renderEventLog() {
        configureListView(app, eventLogListView, activeGameCache.getMoves(),
            move -> app.initAndRender(eventMessageComponentProvider.get(),
                Map.of("move", move, "user", activeGameCache.getUsers().get(move.userId())))
        );
    }
}