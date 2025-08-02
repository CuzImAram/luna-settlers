package de.uniks.stp25.settletp.services;

import static com.sun.javafx.application.PlatformImpl.runLater;
import static de.uniks.stp25.settletp.util.HexTopologyUtil.BORDER_WIDTH_PX;
import static de.uniks.stp25.settletp.util.HexTopologyUtil.RoadKey;
import static de.uniks.stp25.settletp.util.HexTopologyUtil.VertexKey;
import static java.lang.Math.max;
import static java.lang.Math.min;
import static java.lang.Math.pow;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.ingame.components.BuildingComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.cache.GameOverCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import de.uniks.stp25.settletp.util.HexTopologyUtil;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;
import javafx.stage.Screen;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;

@Singleton
public class BoardService {

    public static final AppLogger log = AppLogger.of(BoardService.class);
    // Keep track of instantiated components (one per *physical* edge / vertex for entire session)
    public final Map<String, RoadComponent> roadComponentsByKey = new HashMap<>();
    public final Map<String, BuildingComponent> vertexComponentsByKey = new HashMap<>();
    @Inject
    public BoardGeometryService geometryService;
    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public GameOverCache gameOverCache;
    @Inject
    public ActiveGameService activeGameService;
    @Inject
    public BoardCanvasService boardCanvasService;
    @Inject
    public Provider<RoadComponent> roadProvider;
    @Inject
    public Provider<BuildingComponent> buildingProvider;
    @Inject
    public RobberService robberService;
    /**
     * Holds the action string that must be sent to the server when the user confirms the currently
     * active preview (e.g. "founding-settlement-1", "founding-road-1", …). The value is set by the
     * corresponding @OnEvent handler right before the preview gets activated so the interaction
     * handler of every temporary hitbox can reference it when the user clicks.
     */
    public String currentFoundingAction = null;
    @Inject
    TokenProvider tokenProvider;
    @Inject
    BoardMappingService mappingService;
    @Inject
    App app;
    /**
     * Holds the cube coordinates + side (int[4]) of the settlement that was just placed during the
     * founding phase.  Used to restrict the subsequent road preview to the three edges incident to
     * this particular vertex.
     */
    int[] foundingOriginVertex = null;
    private Pane boardPane;

    /* -----------------------------------------------------------
     *  Listeners that are attached to ActiveGameCache observables
     *  and therefore must be removed in destroy() to avoid memory
     *  leaks and duplicated callbacks when the user re-enters a
     *  game after a leaveGame.
     * --------------------------------------------------------- */
    private Game game;
    // Flag to ensure destroy() is executed only once
    private volatile boolean destroyed = false;
    private ListChangeListener<Building> roadChangeListener;
    /**
     * Remaining hyperlanes that may be placed due to an active "road building" development card.
     *
     * <p>The value is set to {@code 2} when {@link #activateRoadPreview(java.util.function.Predicate, String, boolean)}
     * is invoked with {@code action = "build-road"}. It is decremented each time the player
     * confirms a placement.  The first placement is sent to the backend with the original
     * {@code "build-road"} action so the server can consume (and invalidate) the development card
     * properly.  The second placement is sent with the regular {@code "build"} action because, at
     * that point, the card is already spent and subsequent roads should be treated like ordinary
     * builds.  After the counter reaches {@code 0} the preview is automatically deactivated.
     */
    private int buildRoadRemaining = 0;
    private ListChangeListener<Building> vertexChangeListener;
    private ListChangeListener<Tile> tileChangeListener;
    private ChangeListener<Boolean> boardReadyListener;
    private boolean boardRenderingSetupDone = false;
    private ChangeListener<Boolean> maximizedListener;
    private double scale = 1.0;
    private double mouseX, mouseY;
    private double translateX = 0, translateY = 0;
    private List<Tile> tiles;
    private boolean roadPreviewActive = false;
    /* -------------------------------------------------------------------------
     *  Global component creation (no more FxFor)
     * ---------------------------------------------------------------------- */
    private boolean settlementPreviewActive = false;
    /**
     * Set when the user triggers the settlement founding action <em>before</em> the map topology
     * (and thus the global vertex hitboxes) is ready.  The preview activation is postponed and
     * executed automatically once createGlobalVertexComponents() has finished creating the
     * placeholders.
     */
    private boolean settlementPreviewPending = false;
    private boolean cityPreviewActive = false;
    /**
     * The colour that should be used for the current road preview. Determined when the preview is
     * first activated and reused on every subsequent board re-render so the preview does not get
     * lost.
     */
    private Color roadPreviewColor = Color.LIGHTGRAY;
    private Color settlementPreviewColor = Color.LIGHTGRAY;

    // Store the current road placement predicate for reactivation during build-road phase
    private Predicate<int[]> currentRoadPredicate = null;
    private String currentRoadAction = null;


    @Inject
    public BoardService() {

    }

    /**
     * Helper that returns the canonical key for a road position so both ActiveGameCache and
     * InGameController use identical key strings.
     */
    public static String canonicalRoadKey(RoadKey rk) {
        return ActiveGameCache.canonicalRoadKey(
            new Building(
                rk.x(), rk.y(), rk.z(), null, rk.side(), BuildingEnum.ROAD, null, null));
    }

    public void initialize(Game game, Pane boardPane) {
        this.game = game;
        this.boardPane = boardPane;

        if (activeGameCache != null) {
            // No additional per-Building listeners required – global component maps handle
            // appearance updates automatically via ActiveGameCache observers.

            // Tiles

            if (tileChangeListener == null) {
                tileChangeListener = c -> {
                    updateTileComponents();
                    boardCanvasService.updateTiles(activeGameCache.getTiles());
                    boardCanvasService.updateHarbors(activeGameCache.getHarbors());
                };
                activeGameCache.getTiles().addListener(tileChangeListener);
            }

            boardCanvasService.init(boardPane);

            // Initial components: tiles manual
            updateTileComponents();

            // ---------------------------------------------------------------
            // Board topology readiness handling
            // ---------------------------------------------------------------
            // Instead of listening to the individual topology lists we now wait for the aggregated
            // boardReady flag so both vertices *and* roads are guaranteed to be present before we
            // create any hit-box components.

            if (boardReadyListener == null) {
                boardReadyListener = (obs, wasReady, isReady) -> {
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
                };
                activeGameCache.boardReadyProperty().addListener(boardReadyListener);
            }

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
        // Initialize transforms
        Translate translateTransform = new Translate();
        Scale scaleTransform = new Scale(scale, scale, 0, 0);

        boardPane.getTransforms().addAll(translateTransform, scaleTransform);

        // Get the screen dimensions
        Rectangle2D screenBounds = Screen.getPrimary().getBounds();
        double screenWidth = screenBounds.getWidth();
        double screenHeight = screenBounds.getHeight();

        // Calculate offsets (10% of screen size)
        double horizontalOffset = 0; //screenWidth * 0.1; // 10% of screen width
        double verticalOffset = -screenHeight * 0.1; // 10% of screen height

        // Handle mouse drag for panning
        boardPane.setOnMousePressed((MouseEvent e) -> {
            mouseX = e.getSceneX();
            mouseY = e.getSceneY();
        });

        boardPane.setOnMouseDragged((MouseEvent e) -> {
            double deltaX = e.getSceneX() - mouseX;
            double deltaY = e.getSceneY() - mouseY;

            // Tentative translation values
            double tentativeTranslateX = translateX + deltaX;
            double tentativeTranslateY = translateY + deltaY;

            // Get the scaled dimensions of the board
            double boardWidth = boardPane.getBoundsInLocal().getWidth() * scale;
            double boardHeight = boardPane.getBoundsInLocal().getHeight() * scale;

            double baseMarginX = screenWidth / 2; // How far outside the visible area you can drag
            double scaledMarginX = max(baseMarginX * pow(scale, 1 / 8f),
                screenWidth / 1.5);

            double baseMarginY = screenHeight / 2; // How far outside the visible area you can drag
            double scaledMarginY = max(baseMarginY * pow(scale, 1 / 8f),
                screenHeight / 1.5);

            double minX = screenWidth - boardWidth * 0.9 - scaledMarginX;
            double maxX = screenWidth - boardWidth + min(scaledMarginX * 0.7, boardWidth / 3);

            double minY = screenHeight - boardHeight * 0.9 - scaledMarginY;
            double maxY = screenHeight - boardHeight + min(scaledMarginY * 0.7, boardHeight / 3);

            translateX = Math.max(minX, Math.min(maxX, tentativeTranslateX));
            translateY = Math.max(minY, Math.min(maxY, tentativeTranslateY));

            // Apply the constrained translations
            translateTransform.setX(translateX);
            translateTransform.setY(translateY);

            // Update mouse position for the next drag event
            mouseX = e.getSceneX();
            mouseY = e.getSceneY();
        });

        // Handle scroll for zoom with centering
        final double MIN_SCALE = 0.5; // Adjust as needed
        final double MAX_SCALE = 2.0; // Adjust as needed

        boardPane.setOnScroll((ScrollEvent e) -> {
            if (e.isControlDown()) { // Only zoom when Ctrl is pressed
                double delta = e.getDeltaY() > 0 ? 1.1 : 0.9;
                double newScale = scale * delta;

                // Ensure the scale is within the defined limits
                if (newScale >= MIN_SCALE && newScale <= MAX_SCALE) {
                    scale = newScale;

                    // Simply apply the new scale without modifying translation
                    scaleTransform.setX(scale);
                    scaleTransform.setY(scale);

                    translateTransform.setX(translateX);
                    translateTransform.setY(translateY);
                }
                double boardWidth = boardPane.getBoundsInLocal().getWidth();
                double boardHeight = boardPane.getBoundsInLocal().getHeight();

                translateX = (screenWidth - boardWidth * scale) / 2 + horizontalOffset;
                translateY = (screenHeight - boardHeight * scale) / 2 + verticalOffset;
                translateTransform.setX(translateX);
                translateTransform.setY(translateY);

                e.consume();
            }
        });

        maximizedListener = (obs, wasMaximized, isNowMaximized) -> Platform.runLater(() -> {
                updateHexSizeBinding();
                updateTileComponents();
            }
        );

        ChangeListener<Number> hexsizeChangeListener = (obs, oldVal, newVal) -> {
            double size = newVal.doubleValue();
            if (size > 0) {
                runLater(() -> boardCanvasService.redrawCanvas(size));
            }
        };

        ChangeListener<Number> windowChangeListener = (obs, oldVal, newVal) -> {
            double size = geometryService.hexSizeProperty().get();
            if (size > 0) {
                runLater(() -> boardCanvasService.redrawCanvas(size));
            }
        };

        // add multiple listeners for re-rendering
        app.stage().getScene().widthProperty().addListener(windowChangeListener);
        app.stage().getScene().heightProperty().addListener(windowChangeListener);
        geometryService.hexSizeProperty().addListener(hexsizeChangeListener);
        app.stage().maximizedProperty().addListener(maximizedListener);
    }

    public void setupBoardRendering() {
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
        // happy to take whatever space it is given, independent of its
        // unmanaged children.  Consequently, child bounds no longer influence
        // the surrounding layout and the canvas stays perfectly still.
        // ---------------------------------------------------------------------

        // initial compute
        updateHexSizeBinding();

        if (game == null || !game.started()) {
            return;
        }
        activeGameCache.setGameIdAndInit(game._id());
        robberService.initRobber(boardPane);

        activeGameCache.getMap().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                tiles = newVal.tiles();
                renderBoard();
            }
        });

        // Re-render board whenever a building gets added/updated/removed so visuals stay in
        // sync with the authoritative game state.

        if (activeGameCache.getMap().get() != null) {
            tiles = activeGameCache.getMap().get().tiles();
            renderBoard();
        }
    }

    /**
     * Instantiates a {@link RoadComponent} for <em>every</em> physical road that exists on the
     * current map. Components are created exactly once and kept for the full duration of the game
     * session. Their visual state (road visible / hitbox only) is updated via listeners on the
     * ActiveGameCache building list.
     */
    public void createGlobalRoadComponents() {
        if (roadComponentsByKey.isEmpty()) {
            double hexSize = geometryService.hexSizeProperty().get();
            if (hexSize <= 0) {
                hexSize = 30;
            }
            double roadLen = hexSize;

            for (RoadKey rk : activeGameCache.getRoadPositions()) {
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

                int edgeIdx = HexTopologyUtil.deduceEdgeIndex(
                    rk.side(), rk.x(), rk.y(), rk.z());
                double orientation = HexCoordUtil.roadOrientationDeg(
                    edgeIdx);

                rc.setLength(roadLen);
                rc.setStrokeThickness(BORDER_WIDTH_PX);
                rc.setOrientationDeg(orientation);
                rc.showEmptyHitbox();

                roadComponentsByKey.put(canonKey, rc);
                rc.disableInteraction(); // start inert until preview activation
                boardPane.getChildren().add(rc);
            }

            // Positioning pass so newly added components are not stuck at (0,0)
            updateAllPositions();

            // Listen for building events to switch hitboxes to visible roads and vice versa
            if (roadChangeListener == null) {
                roadChangeListener = change -> updateRoadVisuals();
                activeGameCache.getBuildings().addListener(roadChangeListener);
            }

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

        for (java.util.Map.Entry<String, RoadComponent> entry : roadComponentsByKey.entrySet()) {
            String key = entry.getKey();
            RoadComponent rc = entry.getValue();

            Building b = placed.get(key);
            if (b != null) {
                Color col = ownerColors.getOrDefault(b.owner(),
                    Color.SIENNA);
                rc.showBuilt(col);
                rc.disableInteraction();
            } else if (rc.isBuilt()) {
                rc.showEmptyHitbox();
                rc.disableInteraction();
            }
        }
    }

    /* -------------------------- preview support --------------------------- */

    /**
     * Creates {@link BuildingComponent} placeholders for every vertex of the board.
     */
    void createGlobalVertexComponents() {
        if (!vertexComponentsByKey.isEmpty()) {
            return; // already initialised
        }

        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            hexSize = 30;
        }
        double baseSize = hexSize * 0.28;

        for (VertexKey vk : activeGameCache.getVertexPositions()) {
            String key = vk.x() + "," + vk.y() + "," + vk.z() + "|" + vk.side();
            if (vertexComponentsByKey.containsKey(key)) {
                continue;
            }

            // Components
            BuildingComponent bc = buildingProvider.get();
            // Store userData first so dev label can access coordinates during render()
            bc.setUserData(new int[]{vk.x(), vk.y(), vk.z(), vk.side()});
            bc.setBaseSize(baseSize);
            bc.showEmptyHitbox();
            bc.disableInteraction();

            vertexComponentsByKey.put(key, bc);
            boardPane.getChildren().add(bc);
        }

        updateAllPositions();

        if (vertexChangeListener == null) {
            vertexChangeListener = change -> updateVertexVisuals();
            activeGameCache.getBuildings().addListener(vertexChangeListener);
        }

        updateVertexVisuals();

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
        // ---------------------------------------------------------------------
        // Reset all active vertex previews before we (re-)apply the current
        // visualisation rules.  This prevents situations where a preview that
        // was shown earlier (e.g. while hovering a vertex) lingers on screen
        // when the mouse cursor left the component without JavaFX firing the
        // expected MOUSE_EXITED event – a race condition that can occur when
        // another player places a building and the corresponding vertex
        // component is re-rendered simultaneously.  By clearing any
        // previously active preview first we guarantee that the subsequent
        // logic shows a preview only for the vertex that is actually hovered
        // at this moment so no “ghost” settlement remains visible.
        // ---------------------------------------------------------------------
        for (BuildingComponent bc : vertexComponentsByKey.values()) {
            if (bc != null && bc.isInPreview()) {
                bc.disablePreview();
                // Ensure the placeholder returns to its empty hitbox state so
                // follow-up rules can decide freshly whether a preview should
                // be displayed again (for example if the cursor is still on
                // this vertex).
                bc.showEmptyHitbox();
            }
        }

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

            String key = HexTopologyUtil.canonicalVertexKey(b);
            placed.put(key, b);
        }

        // Owner colour lookup
        java.util.Map<String, Color> ownerColors = new java.util.HashMap<>();
        for (Player p : activeGameCache.getPlayers()) {
            if (p == null || p.userId() == null) {
                continue;
            }
            try {
                ownerColors.put(p.userId(), Color.web(
                    (p.color() == null || p.color().isBlank()) ? "#ff0000" : p.color()));
            } catch (IllegalArgumentException ex) {
                ownerColors.put(p.userId(), Color.RED);
            }
        }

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
                    // Re-check the placement rules so vertices that became illegal
                    Object ud = bc.getUserData();
                    if (ud instanceof int[] data && data.length >= 4) {
                        try {
                            validForPreview = activeGameService.validateSettlementPlacement(
                                data[0], data[2], data[3], foundingMode);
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
                            clickData[0], clickData[2], clickData[3], foundingMode);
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

                        foundingOriginVertex = Arrays.copyOf(clickData, 4);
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
        }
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

        double hexSize = computeOptimalHexSize();
        geometryService.hexSizeProperty().set(hexSize);

        // calculate offset to center board
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (Tile t : activeGameCache.getTiles()) {
            Point2D pix = geometryService.geometryProperty().get().centre(
                new Axial(t.x(), t.z()));
            if (pix == null) {
                pix = HexCoordUtil.axialToPixel(new Axial(t.x(), t.z()), hexSize);
            }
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

        // position roads
        double roadWidth = BORDER_WIDTH_PX;
        roadComponentsByKey.values().forEach(rc -> {
            int[] data = (int[]) rc.getUserData();
            if (data == null || data.length < 4) {
                return;
            }
            int x = data[0], z = data[2], side = data[3];

            RoadLayout lay = computeRoadLayout(x, z, side, hexSize, roadWidth);

            rc.setLength(hexSize);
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
            int x = ud[0]/*, y = ud[1]*/, z = ud[2], side = ud[3];

            Axial axial =
                new Axial(x, z);
            Point2D tileCenter = HexCoordUtil.axialToPixel(
                axial, hexSize);
            int cornerIdx = HexTopologyUtil.apiSideToCornerIndex(side);
            Point2D corner = HexCoordUtil.getHexCorners(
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

        // update mappingService
        double centerOffsetX = (boardPane.getWidth() - boardPixelWidth) / 2 - minX + hexWidth / 2;
        double centerOffsetY = (boardPane.getHeight() - boardPixelHeight) / 2 - minY + hexSize;

        // update offset for canvas
        boardCanvasService.setOffset(offsetX, offsetY);

        // update scale and pos of dynamic tiles
        mappingService.updateLayout(hexSize, centerOffsetX, centerOffsetY);
        robberService.updateLayout(hexSize);

        // redraw
        boardCanvasService.redrawCanvas(hexSize);
        robberService.drawRobber();
    }

    /* ------------------------------------------------ geometry helper ----------------------------- */

    public double computeOptimalHexSize() {
        if (activeGameCache.getTiles().isEmpty()) {
            return geometryService.hexSizeProperty().get();
        }

        // compute min/max f and g for size=1
        double minF = Double.MAX_VALUE, maxF = -Double.MAX_VALUE;
        double minG = Double.MAX_VALUE, maxG = -Double.MAX_VALUE;
        for (Tile t : activeGameCache.getTiles()) {
            double f = HexCoordUtil.SQRT3 * t.x() +
                (HexCoordUtil.SQRT3 / 2) * t.z();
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
        scale *= BoardGeometryService.SIZE_FACTOR;
        return scale;
    }

    /**
     * Releases all heavy-weight objects (JavaFX Nodes, listeners, caches) allocated by this
     * BoardService instance. Should be invoked once when the user leaves the current game. The
     * method is idempotent.
     */
    public void destroy() {
        if (destroyed) {
            return;
        }
        destroyed = true;

        // ------------------------------------------------------------------
        // 1) Detach listeners so ActiveGameCache can be garbage-collected.
        // ------------------------------------------------------------------
        if (tileChangeListener != null) {
            activeGameCache.getTiles().removeListener(tileChangeListener);
            tileChangeListener = null;
        }
        if (roadChangeListener != null) {
            activeGameCache.getBuildings().removeListener(roadChangeListener);
            roadChangeListener = null;
        }
        if (vertexChangeListener != null) {
            activeGameCache.getBuildings().removeListener(vertexChangeListener);
            vertexChangeListener = null;
        }
        if (boardReadyListener != null) {
            activeGameCache.boardReadyProperty().removeListener(boardReadyListener);
            boardReadyListener = null;
        }

        // ------------------------------------------------------------------
        // 2) Remove dynamically created JavaFX Nodes from the scene-graph so they can be collected by the GC.
        // ------------------------------------------------------------------
        if (boardPane != null) {
            roadComponentsByKey.values().forEach(boardPane.getChildren()::remove);
            vertexComponentsByKey.values().forEach(boardPane.getChildren()::remove);
        }
        roadComponentsByKey.clear();
        vertexComponentsByKey.clear();

        // ------------------------------------------------------------------
        // 3) Tell RobberService to clean up its own resources.
        // ------------------------------------------------------------------
        if (robberService != null) {
            robberService.destroy();
        }

        boardCanvasService.destroy();

        // Help GC by removing references
        boardPane = null;
        game = null;
        tiles = null;
    }

    public void updateHexSizeBinding() {
        if (geometryService == null) {
            return;
        }
        int radius = BoardGeometryService.BOARD_RADIUS;
        int cols = radius * 2 + 1;

        double maxHexSizeByWidth = boardPane.getWidth() / (Math.sqrt(3) * (cols - 0.5));
        double maxHexSizeByHeight = boardPane.getHeight() / (2 + 1.5 * (cols - 1));

        double hexSize = Math.min(maxHexSizeByWidth, maxHexSizeByHeight)
            * BoardGeometryService.SIZE_FACTOR;
        if (hexSize < 10) {
            hexSize = 10;
        }
        geometryService.hexSizeProperty().set(hexSize);
    }

    private void renderBoard() {
        if (tiles == null || boardPane == null || boardPane.getWidth() <= 0
            || boardPane.getHeight() <= 0) {
            return;
        }
        updateTileComponents();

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

    /**
     * Calculates all geometric parameters (centre position and orientation) necessary to render a
     * road or its interactive hit-box on the board.
     * <p>
     * The calculation is intentionally kept straight-forward and relies exclusively on HexXXXUtil’s
     * canonical helpers: • {@link HexTopologyUtil#deduceEdgeIndex(int, int, int, int)} to determine
     * the unique edge of <em>this</em> tile that the REST-API side value refers to (no manual
     * coordinate manipulation required). {@link HexCoordUtil#roadOrientationDeg(int)} to obtain the
     * exact pixel position and rotation of that edge.
     * <p>
     * Previous versions applied additional shifts for side&nbsp;7 and&nbsp;11 to compensate for an
     * earlier edge-sharing heuristic.  Since the canonical {@code deduceEdgeIndex} already handles
     * the ambiguity between the two neighbouring tiles, these manual corrections are no longer
     * necessary and in fact caused a systematic off-by-one-tile error for roads of the affected
     * orientations.  Removing the extra offsets restores the correct placement on all 72 edges of
     * the standard Settlers board.
     */
    private RoadLayout computeRoadLayout(int cubeX,
        int cubeZ,
        int apiSide,
        double hexSize,
        double roadWidth) {

        // Determine the unique edge on the given tile that the API side refers to
        int edgeIdx = HexTopologyUtil.apiSideToEdgeIndex(apiSide);

        // Pixel position of the tile centre
        Point2D tileCenter = HexCoordUtil.axialToPixel(
            new Axial(cubeX, cubeZ), hexSize);

        // Mid-point of the chosen edge
        Point2D edgeCenter = HexCoordUtil.roadCenter(
            tileCenter, hexSize, edgeIdx);

        // No additional offset necessary – HexXXXUtil.roadCenter already returns the exact centre
        // of every edge.  Additional shifts caused a visible displacement (one hex height) for
        // roads of orientation side 7 / side 11.

        double orientationDeg = HexCoordUtil.roadOrientationDeg(
            edgeIdx);

        return new RoadLayout(edgeCenter.getX(), edgeCenter.getY(), orientationDeg,
            hexSize,
            roadWidth);
    }

    /**
     * Backwards-compatibility overload without parameters. Delegates to with {@code null} arguments
     * so existing call sites keep compiling.
     */
    public void activateRoadPreview() {
        activateRoadPreview(null, null, true);
    }

    public void activateRoadPreview(String action, boolean deactivateSettlementPreviewAfterwards) {
        activateRoadPreview(null, action, deactivateSettlementPreviewAfterwards);
    }

    /**
     * Activates the road preview on every edge placeholder that matches the supplied
     * {@code placementPredicate}.  If the predicate is {@code null} the controller falls back to
     * the internal validation using. The {@code action} string is forwarded to the backend when the
     * player actually places the road.
     *
     * @param placementPredicate Optional predicate that receives the int[4] cube coordinate (x, y,
     *                           z, side) of a road and returns {@code true} if the preview should
     *                           be enabled for that road.
     * @param action             Action string that should be sent to the backend once a road is
     *                           placed.  May be {@code null} to trigger the legacy founding action
     *                           fallback.
     */
    public void activateRoadPreview(Predicate<int[]> placementPredicate,
        String action, boolean deactivateSettlementPreviewAfterwards) {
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
                currentFoundingAction != null && currentFoundingAction.startsWith(
                    "founding");
        }

        // Initialise "road building" dev-card helper counter.
        if ("build-road".equals(action)) {
            buildRoadRemaining = 2;
        } else {
            buildRoadRemaining = 0;
        }

        // Store the predicate and action for reactivation during build-road phase
        this.currentRoadPredicate = placementPredicate;
        this.currentRoadAction = action;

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
                            (p.color() == null || p.color().isBlank()) ? "#00ff00"
                                : p.color()));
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

            List<RoadKey> incident =
                HexTopologyUtil.enumerateRoadsAtVertex(vx, vz, vSide);

            foundingAllowed = new HashSet<>();
            for (RoadKey rk : incident) {
                String key = ActiveGameCache.canonicalRoadKey(
                    new Building(rk.x(), rk.y(), rk.z(), null,
                        rk.side(), BuildingEnum.ROAD, null, null));
                foundingAllowed.add(key);
            }
        }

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

            List<RoadKey> inc =
                HexTopologyUtil.enumerateRoadsAtVertex(vx, vz, vSide);
            foundingAllowed = new HashSet<>();
            for (RoadKey rk : inc) {
                foundingAllowed.add(
                    ActiveGameCache.canonicalRoadKey(
                        new Building(rk.x(), rk.y(), rk.z(), null,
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
                String key = ActiveGameCache.canonicalRoadKey(
                    new Building(data[0], data[1], data[2], null,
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
                    log.warn("Preview", "External predicate threw: {}",
                        ex.getMessage());
                    valid = false;
                }
            } else {
                try {
                    valid = activeGameService.validateRoadPlacement(
                        data[0], data[2], data[3], BuildingEnum.ROAD);
                } catch (Exception ex) {
                    log.warn("Preview", "Road validation threw: {}", ex.getMessage());
                    valid = false;
                }
            }

            if (!valid) {
                // Don't enable preview on invalid positions
                continue;
            }
            rc.showPreview(playerColor);
            rc.enableInteraction(evt -> {
                int[] clickData = (int[]) rc.getUserData();
                if (clickData == null || clickData.length < 4) {
                    return;
                }
                String act;
                if (action != null && "build-road".equals(action)) {
                    // During the Road-Building dev-card phase every placement must use
                    // the special action so the backend recognises the free build.
                    act = "build-road";
                } else if (action != null) {
                    act = action;
                } else {
                    act = (currentFoundingAction != null ? currentFoundingAction
                        : "founding-road-1");
                }

                log.info("REST",
                    "Sending road createBuilding ({},{},{}) side {} action {}",
                    clickData[0], clickData[1], clickData[2], clickData[3], act);

                activeGameService.createBuilding(act,
                    new CreateBuildingDto(clickData[0], clickData[1], clickData[2],
                        clickData[3],
                        BuildingEnum.ROAD));

                // Update remaining placements for road-building card.
                if (buildRoadRemaining > 0) {
                    buildRoadRemaining--;
                }

                rc.disableInteraction();
                rc.showEmptyHitbox();

                // For build-road events, we need to update road visuals immediately
                // and reactivate the preview for remaining roads
                if ("build-road".equals(act)) {
                    // Force update road visuals to show the newly placed road
                    if (roadPreviewActive && buildRoadRemaining > 0) {
                        deactivateRoadPreview();
                        activateRoadPreview(currentRoadPredicate, currentRoadAction, true);
                    }
                }

                // Deactivate preview automatically once the required number of roads is placed
                if ((deactivateSettlementPreviewAfterwards) || buildRoadRemaining == 0) {
                    deactivateRoadPreview();
                }
                // founding road placed – reset stored origin vertex
                foundingOriginVertex = null;
                evt.consume();
            });
        }
    }

    /**
     * Re-attaches hover handlers and preview colouring for all existing road hitboxes when a board
     * re-render has recreated the Node instances.  Does nothing if not in preview.
     */
    private void reapplyRoadPreview() {
        if (!roadPreviewActive) {
            return;
        }

        // Limit preview to three incident roads during founding phase
        Set<String> foundingAllowed = null;
        boolean foundingMode =
            currentFoundingAction != null && currentFoundingAction.startsWith(
                "founding");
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

            List<RoadKey> inc =
                HexTopologyUtil.enumerateRoadsAtVertex(vx, vz, vSide);
            foundingAllowed = new java.util.HashSet<>();
            for (RoadKey rk : inc) {
                String key = ActiveGameCache.canonicalRoadKey(
                    new de.uniks.stp25.settletp.model.Building(rk.x(), rk.y(), rk.z(),
                        null,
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
                String key = ActiveGameCache.canonicalRoadKey(
                    new Building(data[0], data[1], data[2], null,
                        data[3], BuildingEnum.ROAD, null, null));
                if (!foundingAllowed.contains(key)) {
                    rc.disablePreview();
                    continue;
                }
            }

            boolean valid;
            try {
                valid = activeGameService.validateRoadPlacement(
                    data[0], data[2], data[3], BuildingEnum.ROAD);
            } catch (Exception ex) {
                log.warn("Preview", "Road validation threw during reapply: {}",
                    ex.getMessage());
                valid = false;
            }

            if (valid) {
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

        // Reset dev-card helper counter so future previews start fresh.
        buildRoadRemaining = 0;

        for (RoadComponent rc : roadComponentsByKey.values()) {
            if (rc.isInPreview()) {
                rc.disablePreview();
                rc.showEmptyHitbox();
                rc.disableInteraction();
            }
        }
        // No need to rerender – components already updated.
    }

    /**
     * Activates the settlement preview on every vertex placeholder that matches the supplied
     * {@code placementPredicate}.  If the predicate is {@code null} the default validation logic is
     * used instead – thereby preserving the existing behaviour.  The {@code action} string is
     * forwarded to {@link ActiveGameService#createBuilding(String, CreateBuildingDto)} once the
     * user confirms the placement.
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
    public void activateSettlementPreview(java.util.function.Predicate<int[]>
            placementPredicate,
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
        AtomicReference<Color> playerColorRef =
            new AtomicReference<>(Color.LIGHTGREEN);
        if (tokenProvider != null && tokenProvider.getCurrentUser() != null) {
            String myId = tokenProvider.getCurrentUser()._id();
            activeGameCache.getPlayers().stream()
                .filter(p -> myId.equals(p.userId()))
                .findFirst()
                .ifPresent(p -> {
                    try {
                        playerColorRef.set(Color.web(
                            (p.color() == null || p.color().isBlank()) ? "#00ff00"
                                : p.color()));
                    } catch (IllegalArgumentException ignored) {
                    }
                });
        }

        Color playerColor = playerColorRef.get();
        this.settlementPreviewColor = playerColor;

        // foundingMode still needed for default predicate behaviour and for later road preview
        boolean foundingMode = currentFoundingAction != null &&
            currentFoundingAction.startsWith("founding");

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
                    log.warn("Preview", "External predicate threw: {}",
                        ex.getMessage());
                    valid = false;
                }
            } else {
                // Fallback to old validation logic
                try {
                    valid = activeGameService.validateSettlementPlacement(
                        data[0], data[2], data[3], foundingMode);
                } catch (Exception ex) {
                    log.warn("Preview", "Settlement validation threw: {}",
                        ex.getMessage());
                    valid = false;
                }
            }

            if (!valid) {
                continue;
            }

            // Predicate that re-validates the vertex on every hover event so previews vanish once
            // the placement becomes illegal after the fact (e.g. neighbouring settlement built).
            final int vx = data[0];
            final int vz = data[2];
            final int vSide = data[3];

            Predicate<Building> hoverPredicate;
            if (externalPredicate) {
                hoverPredicate = ignored -> placementPredicate.test(data);
            } else {
                hoverPredicate = ignored -> activeGameService.validateSettlementPlacement(
                    vx, vz, vSide, foundingMode);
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
                        clickData[0], clickData[2], clickData[3],
                        foundingMode);
                }

                if (!stillValid) {
                    evt.consume();
                    return;
                }

                String act = (action != null) ? action :
                    (currentFoundingAction != null ? currentFoundingAction :
                        "founding-settlement-1");

                activeGameService.createBuilding(act,
                    new CreateBuildingDto(clickData[0], clickData[1], clickData[2],
                        clickData[3],
                        BuildingEnum.SETTLEMENT));

                foundingOriginVertex = Arrays.copyOf(clickData, 4);
                bc.disableInteraction();
                bc.showEmptyHitbox();
                deactivateSettlementPreview();
                evt.consume();
            });

        }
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
        for (BuildingComponent bc : vertexComponentsByKey.values()) {
            if (bc.isInPreview()) {
                bc.disablePreview();
                bc.showEmptyHitbox();
                bc.disableInteraction();
            }
        }
    }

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
            log.warn("Preview",
                "Cannot activate city preview – current player is null");
            return;
        }

        int remainingCities = currentPlayer.remainingBuildings()
            .getOrDefault(BuildingEnum.CITY, 0);
        if (remainingCities <= 0) {
            log.info("Preview",
                "Player has no remaining starbases – suppress city preview");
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

            Building b = bc.building;
            if (b.type() != BuildingEnum.SETTLEMENT) {
                continue; // already city or road etc.
            }
            if (!myUserId.equals(b.owner())) {
                continue; // not my settlement
            }

            // Enable preview that shows a city in player's colour
            // Predicate ensures settlement still exists and is owned by the player
            final String buildingId = b._id();
            Predicate<Building> pred = ignored -> activeGameCache.getBuildings().stream()
                .anyMatch(bb ->
                    bb._id().equals(buildingId) && bb.type() == BuildingEnum.SETTLEMENT
                        &&
                        myUserId.equals(bb.owner()));

            bc.enablePreview(playerColor, BuildingType.CITY, pred);

            bc.enableInteraction(evt -> {
                de.uniks.stp25.settletp.model.Building cur = bc.building;
                if (cur == null) {
                    return; // should never happen
                }

                // Revalidate – ensure settlement still present and owned
                boolean stillValid = activeGameCache.getBuildings().stream().anyMatch(
                    bb -> bb._id().equals(cur._id())
                        && bb.type() == BuildingEnum.SETTLEMENT &&
                        myUserId.equals(bb.owner()));

                if (!stillValid) {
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
            return;
        }

        cityPreviewActive = true;
    }

    /* --------------------------------------------------------------------------
     *  City upgrade preview (upgrade settlement -> city)
     * ----------------------------------------------------------------------- */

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
    }

    public void clean() {
        if (roadChangeListener != null) {
            activeGameCache.getBuildings().removeListener(roadChangeListener);
            roadChangeListener = null;
        }
        if (vertexChangeListener != null) {
            activeGameCache.getBuildings().removeListener(vertexChangeListener);
            vertexChangeListener = null;
        }
        if (tileChangeListener != null) {
            activeGameCache.getTiles().removeListener(tileChangeListener);
            tileChangeListener = null;
        }
        if (boardReadyListener != null) {
            activeGameCache.boardReadyProperty().removeListener(boardReadyListener);
            boardReadyListener = null;
        }
        if (maximizedListener != null) {
            app.stage().maximizedProperty().removeListener(maximizedListener);
            maximizedListener = null;
        }

        // Ensure all dynamically instantiated board elements release their listeners
        roadComponentsByKey.values().forEach(rc -> {
            try {
                rc.destroy();
            } catch (Exception ignore) {
            }
        });
        vertexComponentsByKey.values().forEach(vc -> {
            try {
                vc.destroy();
            } catch (Exception ignore) {
            }
        });
        roadComponentsByKey.clear();
        vertexComponentsByKey.clear();
        tiles = null;
        boardPane = null;
        game = null;
        currentFoundingAction = null;
        foundingOriginVertex = null;

        roadPreviewActive = false;
        settlementPreviewActive = false;
        settlementPreviewPending = false;
        cityPreviewActive = false;

        boardRenderingSetupDone = false;

        destroy();
    }

    /**
     * Immutable container with all layout parameters required to render a road or its hitbox.
     */
    private record RoadLayout(double centerX,
                              double centerY,
                              double orientationDeg,
                              double length,
                              double strokeWidth) {

    }

}
