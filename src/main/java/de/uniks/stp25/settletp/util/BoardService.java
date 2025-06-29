package de.uniks.stp25.settletp.util;

import static de.uniks.stp25.settletp.model.enums.Resources.getHarborTexture;
import static de.uniks.stp25.settletp.util.HexGridUtil.BORDER_WIDTH_PX;
import static de.uniks.stp25.settletp.util.HexGridUtil.RoadKey;
import static java.lang.Math.max;

import de.uniks.stp25.settletp.Constants;
import de.uniks.stp25.settletp.controller.ingame.InGameController;
import de.uniks.stp25.settletp.controller.ingame.components.BuildingComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Harbor;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import java.io.InputStream;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.geometry.Point2D;
import javafx.geometry.Rectangle2D;
import javafx.geometry.VPos;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.effect.BlurType;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.scene.transform.Scale;
import javafx.scene.transform.Translate;
import javafx.stage.Screen;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;

@Singleton
public class BoardService {

    public static final AppLogger log = AppLogger.of(BoardService.class);

    @Inject
    public BoardGeometryService geometryService;

    @Inject
    public ActiveGameCache activeGameCache;

    @Inject
    public ActiveGameService activeGameService;

    @Inject
    TokenProvider tokenProvider;

    @Inject
    public Provider<RoadComponent> roadProvider;
    @Inject
    public Provider<BuildingComponent> buildingProvider;

    // Keep track of instantiated components (one per *physical* edge / vertex for entire session)
    private final Map<String, RoadComponent> roadComponentsByKey = new HashMap<>();
    private final Map<String, BuildingComponent> vertexComponentsByKey = new HashMap<>();

    private Pane boardPane;
    private Game game;

    private Canvas boardCanvas; // created lazily once boardPane is ready

    /* -----------------------------------------------------------
     *  Listeners that are attached to ActiveGameCache observables
     *  and therefore must be removed in destroy() to avoid memory
     *  leaks and duplicated callbacks when the user re-enters a
     *  game after a leaveGame.
     * --------------------------------------------------------- */

    private ListChangeListener<Building> roadChangeListener;
    private ListChangeListener<Building> vertexChangeListener;
    private ListChangeListener<Tile> tileChangeListener;
    private ChangeListener<Boolean> boardReadyListener;
    private boolean placeRobber;


    @Inject
    public BoardService() {

    }

    private boolean boardRenderingSetupDone = false;
    private boolean shouldRerenderTiles = true;


    private double scale = 1.0;
    private double mouseX, mouseY;
    private double translateX = 0, translateY = 0;

    private int robberPosX = 0, robberPosY = 0, robberPosZ = 0;

    private List<Tile> tiles;

    public void renderHarborCorners() {
        activeGameCache.getHarbors().forEach(h -> h.getCorners().forEach(c -> {
            this.activateCityPreview();
        }));
    }


    public void initialize(Game game, Pane boardPane) {
        this.game = game;
        this.boardPane = boardPane;
        // ----------------------------------------------------------------------
        // Static board canvas (hex tiles + number chips)
        // ----------------------------------------------------------------------
        boardCanvas = new Canvas();
        // Keep canvas at the back so dynamic nodes render on top
        boardPane.getChildren().addFirst(boardCanvas);

        // Bind canvas size so it always matches boardPane
        boardCanvas.widthProperty().bind(boardPane.widthProperty());
        boardCanvas.heightProperty().bind(boardPane.heightProperty());

        if (activeGameCache != null) {
            // No additional per-Building listeners required – global component maps handle
            // appearance updates automatically via ActiveGameCache observers.

            // Tiles

            if (tileChangeListener == null) {
                tileChangeListener = c -> {
                    shouldRerenderTiles = true;
                    updateTileComponents();
                };
                activeGameCache.getTiles().addListener(tileChangeListener);
            }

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

            // Adjust boundaries based on screen dimensions and scaled board dimensions
            double horizontalMargin = screenWidth * 0.15 * scale; // Scale the margin with the zoom
            double minX = horizontalOffset - horizontalMargin;
            double maxX = screenWidth - boardWidth + horizontalOffset + horizontalMargin;

            double verticalMargin = screenHeight * 0.15 * scale; // Scale the margin with the zoom
            double minY = verticalOffset - verticalMargin;
            double maxY = screenHeight - boardHeight + verticalOffset + verticalMargin;

            // Clamp translations within boundaries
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

                    // Adjust translate to center on mouse pointer
                    double mouseXInCanvas = e.getX();
                    double mouseYInCanvas = e.getY();

                    translateX -= (mouseXInCanvas - translateX) * (delta - 1);
                    translateY -= (mouseYInCanvas - translateY) * (delta - 1);

                    scaleTransform.setX(scale);
                    scaleTransform.setY(scale);
                    translateTransform.setX(translateX);
                    translateTransform.setY(translateY);
                }

                e.consume();
            }
        });

        // add event handler for mouse clicks
        boardPane.addEventHandler(MouseEvent.MOUSE_CLICKED, this::onBoardClick);

        // subscribe to the robbers position and render him
        activeGameService.addDispatcher(this);

        // manually draw intital robber position
        System.err.println("try to set initial rob position");
        Point3D rob = activeGameCache.getLastRob();
        if (rob != null) {
            System.err.println("initial set rob position");
            this.robberPosX = rob.x();
            this.robberPosY = rob.y();
            this.robberPosZ = rob.z();
            drawRobber();
        }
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
        // happy to take whatever space it is given, independent from its
        // unmanaged children.  Consequently child bounds no longer influence
        // the surrounding layout and the canvas stays perfectly still.
        // ---------------------------------------------------------------------

        // Trigger Re-Layout nur bei echten Größenänderungen (z.B. Fenster-Resize). Minimale
        // Schwankungen, die durch das Hinzufügen von Kindern entstehen, werden ignoriert, damit
        // das gesamte Board nach dem Platzieren einer Siedlung nicht jedes Mal neu zentriert wird.

        // initial compute
        updateHexSizeBinding();

        if (game == null || !game.started()) {
            return;
        }
        activeGameCache.setGameIDandInit(game._id());

        activeGameCache.getMap().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                tiles = newVal.tiles();
                shouldRerenderTiles = true;
                renderBoard();
            }
        });

        // Re-render board whenever a building gets added/updated/removed so visuals stay in
        // sync with the authoritative game state.
        activeGameCache.getBuildings()
            .addListener((ListChangeListener<Building>) change -> {
                // Direkt neu rendern, sobald die Gebäude-Liste sich ändert (z.B. neue Straße)
                Platform.runLater(this::renderBoard);
            });

        if (activeGameCache.getMap().get() != null) {
            tiles = activeGameCache.getMap().get().tiles();
            renderBoard();
        }
    }
    /* -------------------------------------------------------------------------
     *  Global component creation (no more FxFor)
     * ---------------------------------------------------------------------- */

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

            for (HexGridUtil.RoadKey rk : activeGameCache.getRoadPositions()) {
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

                int edgeIdx = HexGridUtil.deduceEdgeIndex(
                    rk.side(), rk.x(), rk.y(), rk.z());
                double orientation = HexGridUtil.roadOrientationDeg(
                    edgeIdx);

                rc.setLength(roadLen);
                rc.setStrokeThickness(BORDER_WIDTH_PX);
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

        for (HexGridUtil.VertexKey vk : activeGameCache.getVertexPositions()) {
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

        if (vertexChangeListener == null) {
            vertexChangeListener = change -> updateVertexVisuals();
            activeGameCache.getBuildings().addListener(vertexChangeListener);
        }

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

            String key = canonicalVertexKey(b);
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
    private static String canonicalRoadKey(HexGridUtil.RoadKey rk) {
        return ActiveGameCache.canonicalRoadKey(
            new Building(
                rk.x(), rk.y(), rk.z(), null, rk.side(), BuildingEnum.ROAD, null, null));
    }

    /**
     * Returns the canonical key for a vertex (building) so it matches the representation used in
     * {@link HexGridUtil.VertexKey}. A single physical vertex can be referenced by six different
     * API side values (0,2,4,6,8,10).  The board topology list uses only sides 0 and 6 to describe
     * vertices uniquely.  This helper therefore remaps the incoming coordinate (x,y,z,side) to the
     * equivalent canonical tuple where {@code side ∈ {0,6}} and the {@code (x,y,z)} cube coordinate
     * refers to the hex that owns that canonical side.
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
        IntFunction<String> keyWithSide = canonSide ->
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
                int nz = z + 1;
                int ny = -x - nz;
                return String.format("%d,%d,%d|0", x, ny, nz);
            }
            case 8: { // lower-left corner → neighbour (q-1,r+1), side 0
                int nx = x - 1;
                int nz = z + 1;
                int ny = -nx - nz;
                return String.format("%d,%d,%d|0", nx, ny, nz);
            }
            case 10: { // upper-left corner → neighbour (q,r-1), side 6
                int nz = z - 1;
                int ny = -x - nz;
                return String.format("%d,%d,%d|6", x, ny, nz);
            }
            default:
                // Fallback – should not occur but keeps behaviour stable if server sends odd side
                return String.format("%d,%d,%d|%d", x, y, z, side);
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

        // Alte externe Debug-Labels wurden vollständig entfernt; nichts mehr zu bereinigen.

        double hexSize = computeOptimalHexSize();
        geometryService.hexSizeProperty().set(hexSize);

        // calculate offset to center board
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (Tile t : activeGameCache.getTiles()) {
            Point2D pix = geometryService.geometryProperty().get().centre(
                new HexGridUtil.Axial(t.x(), t.z()));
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
        if (shouldRerenderTiles) {
            drawTilesOnCanvas(hexSize);
        }

        // Die eigentlichen Hex-Knoten wurden vollständig durch Canvas-Rendering ersetzt –
        // es gibt daher keine Tile-Komponenten mehr zu positionieren.

        // position roads
        double roadWidth = BORDER_WIDTH_PX;
        roadComponentsByKey.values().forEach(rc -> {
            int[] data = (int[]) rc.getUserData();
            if (data == null || data.length < 4) {
                return;
            }
            int x = data[0], y = data[1], z = data[2], side = data[3];

            RoadLayout lay = computeRoadLayout(x, y, z, side, hexSize, roadWidth);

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
            int x = ud[0], y = ud[1], z = ud[2], side = ud[3];

            HexGridUtil.Axial axial =
                new HexGridUtil.Axial(x, z);
            Point2D tileCenter = HexGridUtil.axialToPixel(
                axial, hexSize);
            int cornerIdx = HexGridUtil.apiSideToCornerIndex(side);
            Point2D corner = HexGridUtil.getHexCorners(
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
    }


    /**
     * Handle mouse click events for calculating the clicking of tiles
     *
     * @param e MouseEvent
     */
    private void onBoardClick(MouseEvent e) {

        // get coordinates from mouse click
        double localX = e.getX();
        double localY = e.getY();
        System.err.println("Click received on position :" + localX + "," + localY);

        // remove centering
        double boardX = localX - boardPane.getWidth() / 2.0;
        double boardY = localY - boardPane.getHeight() / 2.0;
        System.err.println("boardX: " + boardX + ", boardY: " + boardY);

        // calc tile from pixel with help of axial coordinates
        double hexSize = geometryService.hexSizeProperty().get();
        HexGridUtil.Axial axial = HexGridUtil.pixelToAxial(
            new javafx.geometry.Point2D(boardX, boardY), hexSize);

        Tile clicked = activeGameCache.getTiles().stream()
            .filter(t -> t.x() == axial.q() && t.z() == axial.r())
            .findFirst()
            .orElse(null);

        if (clicked != null) {
            System.out.printf("Hex getroffen: (%d,%d,%d)  Typ=%s Nummer=%d%n",
                clicked.x(), clicked.y(), clicked.z(), clicked.type(), clicked.numberToken());

            // place robber if allowed
            this.updateRobberPos(clicked);

        } else {
            System.out.println("Klick außerhalb des Spielfelds");
        }

    }

    public double computeOptimalHexSize() {
        if (activeGameCache.getTiles().isEmpty()) {
            return geometryService.hexSizeProperty().get();
        }

        // compute min/max f and g for size=1
        double minF = Double.MAX_VALUE, maxF = -Double.MAX_VALUE;
        double minG = Double.MAX_VALUE, maxG = -Double.MAX_VALUE;
        for (Tile t : activeGameCache.getTiles()) {
            double f = HexGridUtil.SQRT3 * t.x() +
                (HexGridUtil.SQRT3 / 2) * t.z();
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

    /* ---------------------------------------------------------------------
     *  Canvas-based tile drawing
     * ------------------------------------------------------------------ */

    // Lazy loaded tile textures
    private static final java.util.Map<TileType, Image> TILE_TEXTURES =
        new java.util.EnumMap<>(TileType.class);

    private static Image textureFor(TileType type) {
        return TILE_TEXTURES.computeIfAbsent(type, t -> {
            String path = "/de/uniks/stp25/settletp/assets/map/tiles/" + t.getAssetFileName();
            InputStream in = InGameController.class.getResourceAsStream(path);
            if (in == null) {
                return null;
            }
            return new Image(in);
        });
    }

    public void drawTilesOnCanvas(double hexSize) {
        if (boardCanvas == null || tiles.isEmpty()) {
            return;
        }
        GraphicsContext gc = boardCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, boardCanvas.getWidth(), boardCanvas.getHeight());
        activeGameCache.getTiles().forEach(t -> {
            drawTile(t, gc, hexSize);
            drawNumber(t, gc, hexSize);
        });
        Image harborEdgeTexture = new Image(
            Objects.requireNonNull(BoardService.class.getResourceAsStream(
                "/de/uniks/stp25/settletp/assets/map/harbors/trading_platform.png")));
        activeGameCache.getHarbors().forEach(h -> {
            h.getCorners().forEach(c -> {
                Point2D center = c.getRenderPosition(hexSize,
                    new Point2D(boardPane.getWidth() / 2, boardPane.getHeight() / 2));
                double imgW = harborEdgeTexture.getWidth();
                double imgH = harborEdgeTexture.getHeight();
                if (imgW > 0 && imgH > 0) {
                    double box = hexSize / 2;
                    double scale = max(box / imgW, box / imgH);
                    double drawW = imgW * scale;
                    double drawH = imgH * scale;
                    double drawX = center.getX() - drawW / 2;
                    double drawY = center.getY() - drawH / 2;
                    gc.drawImage(harborEdgeTexture, drawX, drawY, drawW, drawH);
                }
            });
        });
        activeGameCache.getHarbors().forEach(h -> {
            drawHarbor(h, gc, hexSize);
        });
    }

    public void drawHarbor(Harbor harbor, GraphicsContext gc, double hexSize) {
        Point2D center = harbor.getRenderPosition(hexSize,
            new Point2D(boardPane.getWidth() / 2, boardPane.getHeight() / 2));
        // Hex corners in screen space
        Point2D[] corners = HexGridUtil.getHexCorners(center, hexSize);

        double[] xs = new double[6];
        double[] ys = new double[6];
        for (int i = 0; i < 6; i++) {
            xs[i] = corners[i].getX();
            ys[i] = corners[i].getY();
        }

        // ---- draw textured fill --------------------------------------
        gc.setLineWidth(0);
        gc.save();
        gc.beginPath();
        gc.moveTo(xs[0], ys[0]);
        for (int i = 1; i < 6; i++) {
            gc.lineTo(xs[i], ys[i]);
        }
        gc.closePath();
        gc.clip();

        Image tex = getHarborTexture(harbor.type());
        if (tex != null) {
            double imgW = tex.getWidth();
            double imgH = tex.getHeight();
            if (imgW > 0 && imgH > 0) {
                double box = hexSize * 1.5;
                double scale = max(box / imgW, box / imgH);
                double drawW = imgW * scale;
                double drawH = imgH * scale;
                double drawX = center.getX() - drawW / 2;
                double drawY = center.getY() - drawH / 2;
                gc.drawImage(tex, drawX, drawY, drawW, drawH);
            }
        }
        gc.restore();

        shouldRerenderTiles = false;
    }

    /**
     * handle incoming events from the robber
     */
    @OnEvent("rob")
    private void handleRobEvents() {

        this.placeRobber = true;

        System.err.println("rob tried to be placed");
        Point3D rob = activeGameCache.getLastRob();

        if (rob != null) {
            System.err.println("rob at position: " + rob.x() + " " + rob.y() + " " + rob.z());

            this.robberPosX = rob.x();
            this.robberPosY = rob.y();
            this.robberPosZ = rob.z();

            drawRobber();
        }
    }

    /**
     * updates the robber position if the player is currently allowed or forced
     *
     * @param tile the position where the player shall be placed
     */
    private void updateRobberPos(Tile tile) {

        // only do if a replacement of robber is requested
        if (this.placeRobber) {

            // get list of possible targets
            List<Player> players = adjacentOwners(tile);

            if (players == null || players.isEmpty()) {
                log.info("BS", "Tile for new Robber position had no neighbouring player!");
                return; // return and keep placeRobber flag to true so user can choose another tile
            }

            // remove the own player
            String ownPlayerID = this.activeGameCache.getCurrentPlayerProperty().get().userId();
            players.removeIf(p -> ownPlayerID.equals(p.userId()));

            if (players.isEmpty()) {
                log.info("BS",
                    "Tile for new Robber position had only the user itself as a neighbour!");
                return; // return and keep placeRobber flag to true so user can choose another tile
            }

            if (players.size() == 1) {
                // there is only one other player available, choose them
                log.info("BS", "Rob the only player " + players.getFirst().userId());
                activeGameService.robPlayer(this.activeGameCache.getPlayers().getFirst().userId(),
                    this.robberPosX, this.robberPosY, this.robberPosZ);
                this.placeRobber = false;
                return;
            } else {
                // there are multiple players to choose from

                // currently choose the last one :)
                // TODO: make popup for choosing target
                log.info("BS", "There are multiple players to rob from: " + players);
                activeGameService.robPlayer(this.activeGameCache.getPlayers().getLast().userId(),
                    this.robberPosX, this.robberPosY, this.robberPosZ);

                this.placeRobber = false;
                return;
            }
        }
    }

    /**
     * redraw the position of the robber this function will completely re-render the map
     */
    private void drawRobber() {
        GraphicsContext gc = boardCanvas.getGraphicsContext2D();

        // clear the canvas
        gc.clearRect(0, 0, boardCanvas.getWidth(), boardCanvas.getHeight());

        // redraw everything
        // normally shouldRenderTiles is disabled for performance optimisations
        boolean previousRedraw = this.shouldRerenderTiles;
        this.shouldRerenderTiles = true;
        this.updateAllPositions();
        this.shouldRerenderTiles = previousRedraw;

        // get center of tile
        double hexSize = geometryService.hexSizeProperty().get();
        Point2D pos = HexGridUtil.axialToPixel(new HexGridUtil.Axial(robberPosX, robberPosZ),
            hexSize);

        // center on screen
        double centerX = pos.getX() + boardPane.getWidth() / 2.0;
        double centerY = pos.getY() + boardPane.getHeight() / 2.0;

        // debug drawing replace with robber
        gc.setFill(Color.RED);
        gc.fillOval(centerX - 4, centerY - 4, 8, 8);
    }

    public List<Player> adjacentOwners(Tile tile) {

        int q = tile.x();
        int r = tile.z();
        // get all vertices
        List<HexGridUtil.VertexKey> vertices =
            HexGridUtil.enumerateAdjacentVertices(q, r);

        // optimize comparison
        Set<String> vertexKeyStrings = vertices.stream()
            .map(v -> v.x() + "," + v.y() + "," + v.z() + "|" + v.side())
            .collect(Collectors.toSet());

        Set<String> ownerIds = new HashSet<>();

        for (Building b : activeGameCache.getBuildings()) {
            if (b.type() != BuildingEnum.SETTLEMENT &&
                b.type() != BuildingEnum.CITY) {
                continue;
            }

            // check canonical key of building vertex
            String buildingVertexKey = canonicalVertexKey(b);

            if (vertexKeyStrings.contains(buildingVertexKey)) {
                ownerIds.add(b.owner()); // add owner to list
            }
        }

        if (ownerIds.isEmpty()) {
            return null; // there was no settlement or city
        }

        // make list of players
        List<Player> result = activeGameCache.getPlayers().stream()
            .filter(p -> ownerIds.contains(p.userId()))
            .collect(Collectors.toList());

        return result;
    }

    private void drawTile(Tile tile, GraphicsContext gc, double hexSize) {
        Point2D hexCoords = HexGridUtil.axialToPixel(
            new HexGridUtil.Axial(tile.x(), tile.z()), hexSize);
        Point2D center = new Point2D(hexCoords.getX() + boardPane.getWidth() / 2,
            hexCoords.getY() + boardPane.getHeight() / 2);
        // Hex corners in screen space
        Point2D[] corners = HexGridUtil.getHexCorners(center, hexSize);

        double[] xs = new double[6];
        double[] ys = new double[6];
        for (int i = 0; i < 6; i++) {
            xs[i] = corners[i].getX();
            ys[i] = corners[i].getY();
        }

        // ---- draw textured fill --------------------------------------
        gc.setLineWidth(BORDER_WIDTH_PX);
        gc.setStroke(Color.web("#354351"));
        gc.save();
        gc.beginPath();
        gc.moveTo(xs[0], ys[0]);
        for (int i = 1; i < 6; i++) {
            gc.lineTo(xs[i], ys[i]);
        }
        gc.closePath();
        gc.clip();

        Image tex = textureFor(tile.type());
        if (tex != null) {
            double imgW = tex.getWidth();
            double imgH = tex.getHeight();
            if (imgW > 0 && imgH > 0) {
                double box = hexSize * 2;
                double scale = max(box / imgW, box / imgH);
                double drawW = imgW * scale;
                double drawH = imgH * scale;
                double drawX = center.getX() - drawW / 2;
                double drawY = center.getY() - drawH / 2;
                gc.drawImage(tex, drawX, drawY, drawW, drawH);
            }
        }
        gc.restore();

        // stroke border
        gc.strokePolygon(xs, ys, 6);
    }

    private void drawNumber(Tile t, GraphicsContext gc, double hexSize) {
        Point2D hexCoords = HexGridUtil.axialToPixel(
            new HexGridUtil.Axial(t.x(), t.z()), hexSize);
        Point2D center = new Point2D(hexCoords.getX() + boardPane.getWidth() / 2,
            hexCoords.getY() + boardPane.getHeight() / 2);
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
            gc.setFont(
                javafx.scene.text.Font.font("Orbitron", FontWeight.BLACK, scale));
            gc.setTextAlign(TextAlignment.CENTER);
            gc.setTextBaseline(VPos.CENTER);

            /* -------------------------- Outline (gleichmäßig außen) --------------- */
            // Wir zeichnen die Kontur als mehrfach versetzte schwarze Schrift. Dadurch liegt
            // sie vollständig außerhalb der weißen Ziffer und besitzt rundherum die gleiche
            // visuelle Stärke.

            String numStr = String.valueOf(t.numberToken());

            double outlinePx = max(scale * 0.06,
                0.8); // gewünschte Dicke der Outline in Pixeln

            gc.setFill(Color.BLACK);
            gc.setFont(Font.font("Orbitron", FontWeight.BLACK, scale));

            // Uniformer Rand: Text in vielen Winkelrichtungen leicht versetzt zeichnen
            // (radiale Sampling-Methode).  Dadurch entstehen keine ausgeprägten „Zacken“ wie
            // bei der 8-Richtungs-Variante.

            for (int deg = 0; deg < 360; deg += 15) { // 24 Samples
                double rad = Math.toRadians(deg);
                double dx = Math.cos(rad) * outlinePx;
                double dy = Math.sin(rad) * outlinePx;
                gc.fillText(numStr, center.getX() + dx, center.getY() + dy);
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
            gc.setFill(Color.WHITE);
            gc.setFont(Font.font("Orbitron", FontWeight.BLACK, scale));
            gc.fillText(numStr, center.getX(), center.getY());

            // Effekt und Strichbreite zurücksetzen
            gc.setEffect(null);
            gc.setLineWidth(1.0);
        }
    }

    private static double calcNumber(int number) {
        double p = Math.min(number - 1, 13 - number) / 36.0;
        double pMin = 1.0 / 36.0;
        double pMax = 5.0 / 36.0;
        return 0.5 + (p - pMin) / (pMax - pMin) * 0.5;
    }

    public void updateHexSizeBinding() {
        if (geometryService == null) {
            return;
        }
        int radius = 2;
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
        if (tiles == null || boardPane.getWidth() <= 0 || boardPane.getHeight() <= 0) {
            return;
        }
        // Renderer entfällt – Komponenten werden über ObservableLists erzeugt.
        updateTileComponents();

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
     * HexGridUtil’s canonical helpers: • {@link HexGridUtil#deduceEdgeIndex(int, int, int, int)} to
     * determine the unique edge of <em>this</em> tile that the REST-API side value refers to (no
     * manual coordinate manipulation required). •
     * {@link HexGridUtil#roadCenter(javafx.geometry.Point2D, double, int, double)} and
     * {@link HexGridUtil#roadOrientationDeg(int)} to obtain the exact pixel position and rotation
     * of that edge.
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
        Point2D tileCenter = HexGridUtil.axialToPixel(
            new HexGridUtil.Axial(cubeX, cubeZ), hexSize);

        // Mid-point of the chosen edge
        Point2D edgeCenter = HexGridUtil.roadCenter(
            tileCenter, hexSize, edgeIdx, roadWidth);

        // No additional offset necessary – HexGridUtil.roadCenter already returns the exact centre
        // of every edge.  Additional shifts caused a visible displacement (one hex height) for
        // roads of orientation side 7 / side 11.

        double orientationDeg = HexGridUtil.roadOrientationDeg(
            edgeIdx);

        return new RoadLayout(edgeCenter.getX(), edgeCenter.getY(), orientationDeg,
            hexSize,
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
    public String currentFoundingAction = null;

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
     * {@link ActiveGameService#validateRoadPlacement(int, int, int, int, BuildingEnum)}. The
     * {@code action} string is forwarded to the backend when the player actually places the road.
     *
     * @param placementPredicate Optional predicate that receives the int[4] cube coordinate (x, y,
     *                           z, side) of a road and returns {@code true} if the preview should
     *                           be enabled for that road.
     * @param action             Action string that should be sent to the backend once a road is
     *                           placed.  May be {@code null} to trigger the legacy founding action
     *                           fallback.
     */
    public void activateRoadPreview(Predicate<int[]> placementPredicate,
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
                currentFoundingAction != null && currentFoundingAction.startsWith(
                    "founding");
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

            List<HexGridUtil.RoadKey> incident =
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

            List<HexGridUtil.RoadKey> inc =
                HexGridUtil.enumerateRoadsAtVertex(vx, vz, vSide);
            foundingAllowed = new HashSet<>();
            for (HexGridUtil.RoadKey rk : inc) {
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

            log.info("Preview", "Activating road preview for ({},{},{}) side {}",
                data[0],
                data[1], data[2], data[3]);
            rc.showPreview(playerColor);
            rc.enableInteraction(evt -> {
                int[] clickData = (int[]) rc.getUserData();
                if (clickData == null || clickData.length < 4) {
                    return;
                }
                String act = (action != null) ? action :
                    (currentFoundingAction != null ? currentFoundingAction
                        : "founding-road-1");

                log.info("REST",
                    "Sending road createBuilding ({},{},{}) side {} action {}",
                    clickData[0], clickData[1], clickData[2], clickData[3], act);

                activeGameService.createBuilding(act,
                    new CreateBuildingDto(clickData[0], clickData[1], clickData[2],
                        clickData[3],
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

            List<HexGridUtil.RoadKey> inc =
                HexGridUtil.enumerateRoadsAtVertex(vx, vz, vSide);
            foundingAllowed = new java.util.HashSet<>();
            for (HexGridUtil.RoadKey rk : inc) {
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
                    data[0], data[1], data[2], data[3], BuildingEnum.ROAD);
            } catch (Exception ex) {
                log.warn("Preview", "Road validation threw during reapply: {}",
                    ex.getMessage());
                valid = false;
            }

            if (valid) {
                log.info("Preview", "Reapply road preview for ({},{},{}) side {}",
                    data[0],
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
     * ({@link ActiveGameService#validateSettlementPlacement(int, int, int, int, boolean)}) is used
     * instead – thereby preserving the existing behaviour.  The {@code action} string is forwarded
     * to {@link ActiveGameService#createBuilding(String, CreateBuildingDto)} once the user confirms
     * the placement.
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
                    log.warn("Preview", "External predicate threw: {}",
                        ex.getMessage());
                    valid = false;
                }
            } else {
                // Fallback to old validation logic
                try {
                    valid = activeGameService.validateSettlementPlacement(
                        data[0], data[1], data[2], data[3], foundingMode);
                } catch (Exception ex) {
                    log.warn("Preview", "Settlement validation threw: {}",
                        ex.getMessage());
                    valid = false;
                }
            }

            if (!valid) {
                if (Constants.DEV_MODE) {
                    log.debug("Preview",
                        "Vertex ({},{},{}) side {} filtered out by validation",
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

            Predicate<Building> hoverPredicate;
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
                        clickData[0], clickData[1], clickData[2], clickData[3],
                        foundingMode);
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

                log.info("Place", "Request settlement ({},{},{}) side {} action {}",
                    clickData[0],
                    clickData[1], clickData[2], clickData[3], act);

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
        log.debug("Preview",
            "deactivateSettlementPreview – resetting all vertex components");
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
            Predicate<Building> pred = ignored -> {
                return activeGameCache.getBuildings().stream().anyMatch(bb ->
                    bb._id().equals(buildingId) && bb.type() == BuildingEnum.SETTLEMENT
                        &&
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
                    bb -> bb._id().equals(cur._id())
                        && bb.type() == BuildingEnum.SETTLEMENT &&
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
            log.info("Preview",
                "No eligible settlements for city upgrade – preview not shown");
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
    }

}
