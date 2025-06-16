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
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import de.uniks.stp25.settletp.Constants;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Comparator;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.geometry.VPos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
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
    public Provider<TimeDiceComponent> timeDiceComponentProvider;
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

    // Legacy mappings kept for compatibility with code paths that have not yet been migrated away
    // from the old per-Building component management. They are no longer populated but remain to
    // avoid compilation errors in rarely used fallback routines.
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

    // Placeholder components for every vertex of the board. They remain for the whole session
    // and switch their visual state depending on preview or built status.
    private final java.util.List<BuildingComponent> settlementPreviewHitboxes = new java.util.ArrayList<>();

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

                rc.configureAsHitbox(roadLen, roadWidth, orientation, false);

                // Re-render so DEV label picks up userData coordinates
                if (Constants.DEV_MODE) {
                    rc.setDevText(null); // triggers render()
                }

                roadComponentsByKey.put(canonKey, rc);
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
                int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.deduceEdgeIndex(
                    b.side(), b.x(), b.y(), b.z());
                double orientation = de.uniks.stp25.settletp.util.HexGridUtil.roadOrientationDeg(
                    edgeIdx);

                javafx.scene.paint.Color col = ownerColors.getOrDefault(b.owner(),
                    javafx.scene.paint.Color.SIENNA);

                rc.configureAsRoad(roadLen, roadWidth, orientation, col);
            } else {
                // remains hitbox (invisible outline)
                int[] data = (int[]) rc.getUserData();
                if (data != null && data.length >= 4) {
                    int side = data[3];
                    int x = data[0], y = data[1], z = data[2];
                    int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.deduceEdgeIndex(side, x,
                        y, z);
                    double orientation = de.uniks.stp25.settletp.util.HexGridUtil.roadOrientationDeg(
                        edgeIdx);
                    rc.configureAsHitbox(roadLen, roadWidth, orientation, false);
                }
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
            bc.configureAsHitbox(baseSize, false);

            if (Constants.DEV_MODE) {
                bc.setDevText(null);
            }

            vertexComponentsByKey.put(key, bc);
            settlementPreviewHitboxes.add(bc);
            boardPane.getChildren().add(bc);
        }

        updateAllPositions();

        activeGameCache.getBuildings().addListener(
            (javafx.collections.ListChangeListener<Building>) change -> updateVertexVisuals());

        updateVertexVisuals();
    }

    /**
     * Updates the appearance of every vertex placeholder depending on whether a settlement/city is
     * present at that position.
     */
    private void updateVertexVisuals() {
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

            Building b = placed.get(key);
            if (b == null) {
                // empty vertex → plain hitbox
                bc.configureAsHitbox(baseSize, false);
            } else {
                de.uniks.stp25.settletp.model.enums.BuildingType bt =
                    (b.type() == BuildingEnum.CITY) ? BuildingType.CITY : BuildingType.SETTLEMENT;
                javafx.scene.paint.Color col = ownerColors.getOrDefault(b.owner(),
                    javafx.scene.paint.Color.GREY);
                bc.configureAsBuilding(bt, baseSize, col);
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

            // Bind listeners to (re)render components when lists change

            // Central rendering via FxFor – automatic updates when list changes. Manual listener
            // no longer required.
            // Remove mapping entries when underlying Building objects vanish so layout updates don't
            // try to access stale components.  The actual rendering of new/changed vertices is now
            // handled via FxFor (see setupVertexFxFor()).
            vertices.addListener((javafx.collections.ListChangeListener<Building>) change -> {
                while (change.next()) {
                    if (change.wasRemoved()) {
                        for (Building rem : change.getRemoved()) {
                            vertexNodes.remove(rem);
                        }
                    }
                }
            });

            // Keep internal roadNodes map in sync with building list so updateAllPositions works
            roads.addListener((javafx.collections.ListChangeListener<Building>) change -> {
                while (change.next()) {
                    if (change.wasRemoved()) {
                        for (Building rem : change.getRemoved()) {
                            roadNodes.remove(rem);
                        }
                    }
                }
            });

            // Tiles
            activeGameCache.getTiles().addListener(
                (javafx.collections.ListChangeListener<de.uniks.stp25.settletp.model.Tile>) c -> updateTileComponents());

            // Initial components: tiles manual
            updateTileComponents();

            // Defer creation of the global vertex/road components until the topology lists are
            // available (populated asynchronously after the map has been fetched).
            activeGameCache.getRoadPositions().addListener(
                (javafx.collections.ListChangeListener<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey>) c ->
                    createGlobalRoadComponents());

            activeGameCache.getVertexPositions().addListener(
                (javafx.collections.ListChangeListener<de.uniks.stp25.settletp.util.HexGridUtil.VertexKey>) c ->
                    createGlobalVertexComponents());

            // In case topology has already been computed before initialise() runs (unlikely but
            // possible when switching games very quickly) we trigger an initial creation attempt
            // immediately.
            createGlobalRoadComponents();
            createGlobalVertexComponents();
        }

        // update when pane resized
        paneSizeListener = (obs, o, n) -> updateAllPositions();
        boardPane.widthProperty().addListener(paneSizeListener);
        boardPane.heightProperty().addListener(paneSizeListener);
    }

    private void updateRoadComponents() {
        // ---------------------------------- cleanup removed ----------------------------
        roadNodes.keySet().removeIf(b -> {
            if (!roads.contains(b)) {
                RoadComponent rc = roadNodes.get(b);
                boardPane.getChildren().remove(rc);
                return true;
            }

            return false;
        });

        // Helper map ownerId -> Color
        java.util.Map<String, Color> ownerColors = new java.util.HashMap<>();
        for (Player p : activeGameCache.getPlayers()) {
            if (p == null || p.userId() == null) {
                continue;
            }
            try {
                ownerColors.put(p.userId(), Color.web(
                    (p.color() == null || p.color().isBlank()) ? "#a0522d" : p.color()));
            } catch (IllegalArgumentException ex) {
                ownerColors.put(p.userId(), Color.SIENNA);
            }
        }

        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            hexSize = 30; // fallback default
        }
        double roadLen = hexSize;
        double roadWidth = de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent.strokeWidth(
            hexSize);

        boolean anyChange = false;

        // ------------------------------ add / update -----------------------------------
        for (Building b : roads) {
            RoadComponent rc = roadNodes.get(b);
            boolean created = false;
            if (rc == null) {
                rc = roadProvider.get();
                roadNodes.put(b, rc);
                boardPane.getChildren().add(rc);
                created = true;
            }

            rc.building = b;

            int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.deduceEdgeIndex(
                b.side(), b.x(), b.y(), b.z());
            double orientation = de.uniks.stp25.settletp.util.HexGridUtil.roadOrientationDeg(
                edgeIdx);
            Color col = ownerColors.getOrDefault(b.owner(), Color.SIENNA);

            // Always (re)configure to ensure showRoad flag & color are correct
            rc.configureAsRoad(roadLen, roadWidth, orientation, col);

            // Log coordinates of newly configured road component for debugging coverage
            log.info("Create", "Road at edge ({},{},{}) side {}", b.x(), b.y(), b.z(), b.side());
            rc.toFront();

            if (created) {
                anyChange = true;
            }
        }

        // Reposition all components if we added new ones so they don't linger at (0,0)
        if (anyChange) {
            updateAllPositions();
        }
    }

    private void updateVertexComponents() {
        boolean anyChange = false; // track if we created at least one new component
        vertexNodes.keySet().removeIf(b -> {
            if (!vertices.contains(b)) {
                BuildingComponent bc = vertexNodes.get(b);
                // Recycle Komponente als leeres Vertex statt sie zu entfernen.
                if (bc != null) {
                    bc.configureAsHitbox(geometryService.hexSizeProperty().get() * 0.28, false);
                    bc.setUserData(new int[]{b.x(), b.y(), b.z(), b.side()});
                }
                return true; // mapping wird aus vertexNodes entfernt
            }
            return false;
        });

        // Helper: map ownerId -> colour for quick lookup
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

        double buildingBase = geometryService.hexSizeProperty().get() * 0.28;

        for (Building b : vertices) {
            BuildingComponent bc = vertexNodes.get(b);

            if (bc == null) {
                // Versuche existierende Platzhalter-Komponente zu finden und zu „recyclen“
                int apiSideKey = b.side();
                String keyMatch = b.x() + "_" + b.y() + "_" + b.z() + "_" + apiSideKey;
                for (BuildingComponent placeholder : settlementPreviewHitboxes) {
                    int[] ud = (int[]) placeholder.getUserData();
                    if (ud != null) {
                        String pk = ud[0] + "_" + ud[1] + "_" + ud[2] + "_" + ud[3];
                        if (pk.equals(keyMatch)) {
                            bc = placeholder;
                            break;
                        }
                    }
                }
            }

            if (bc == null) {
                bc = buildingProvider.get();
            }

            if (!boardPane.getChildren().contains(bc)) {
                boardPane.getChildren().add(bc);
                anyChange = true;     // new node added -> will need repositioning
            }

            bc.building = b;

            // Determine building type (settlement / city)
            BuildingType bt =
                (b.type() == BuildingEnum.CITY) ? BuildingType.CITY : BuildingType.SETTLEMENT;

            Color col = ownerColors.getOrDefault(b.owner(), Color.GREY);

            bc.configureAsBuilding(bt, buildingBase, col);

            // Log coordinates of newly configured vertex building for debugging coverage
            log.info("Create", "Vertex building {} at ({},{},{}) side {}", bt, b.x(), b.y(), b.z(),
                b.side());
            bc.toFront();

            // Ensure lookup map stays up to date so future layout passes reposition this node.
            vertexNodes.put(b, bc);

            // DEV coordinate label is now part of BuildingComponent itself
        }

        // Ensure that vertex components render above roads (inverse order)
        vertexComponentsByKey.values().forEach(javafx.scene.Node::toFront);

        // Recalculate the position of all board elements if we added new vertices so that they
        // don’t stick at their default (0,0) location until the next resize event occurs.
        if (anyChange) {
            updateAllPositions();
        }

    }

    /* ----------------------------- Tiles -------------------------------------- */
    private void updateTileComponents() {
        // Canvas‐basierte Darstellung: lediglich Hitboxen aktualisieren und neu layouten.
        createSettlementHitboxes(javafx.scene.paint.Color.TRANSPARENT);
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
        });

        // Reposition placeholders (BuildingType.NONE)
        for (BuildingComponent bc : settlementPreviewHitboxes) {
            if (bc.getBuildingType() != de.uniks.stp25.settletp.model.enums.BuildingType.NONE) {
                continue;
            }
            int[] ud = (int[]) bc.getUserData();
            if (ud == null || ud.length < 4) {
                continue;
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
        }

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
        javafx.scene.paint.Color outlineCol = javafx.scene.paint.Color.web("#5f5f5f");
        gc.setStroke(outlineCol);

        for (de.uniks.stp25.settletp.model.Tile t : activeGameCache.getTiles()) {
            javafx.geometry.Point2D center = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
                new de.uniks.stp25.settletp.util.HexGridUtil.Axial(t.x(), t.z()), hexSize);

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
            if (t.numberToken() > 0) {
                gc.setFill(javafx.scene.paint.Color.WHITE);
                gc.setFont(new javafx.scene.text.Font(hexSize * 0.6));
                gc.setTextAlign(TextAlignment.CENTER);
                gc.setTextBaseline(VPos.CENTER);
                gc.fillText(String.valueOf(t.numberToken()), cx, cy);
                gc.setStroke(javafx.scene.paint.Color.BLACK);
                gc.strokeText(String.valueOf(t.numberToken()), cx, cy);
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

        java.util.Iterator<BuildingComponent> it = settlementPreviewHitboxes.iterator();
        while (it.hasNext()) {
            BuildingComponent ph = it.next();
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
                boardPane.getChildren().remove(ph);
                it.remove();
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

        // After every board re-render we must re-attach the settlement preview handlers because
        // all hitbox nodes were recreated. Do this only when the settlement preview is currently
        // active and the road preview is inactive (mutually exclusive modes).
        if (settlementPreviewActive && !roadPreviewActive) {
            reapplySettlementPreview();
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
        setFoundingSettlement2Text();
    }

    @OnEvent("roll")
    private void handleRoll(Map<String, Object> event) {
        activeGameService.rollDice();
        setRollText();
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
        }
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

    /* -------------------------- preview support --------------------------- */
    private boolean roadPreviewActive = false;
    private boolean settlementPreviewActive = false;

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
        int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.deduceEdgeIndex(
            apiSide, cubeX, cubeY, cubeZ);

        // Pixel position of the tile centre
        javafx.geometry.Point2D tileCenter = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(cubeX, cubeZ), hexSize);

        // Mid-point of the chosen edge
        javafx.geometry.Point2D edgeCenter = de.uniks.stp25.settletp.util.HexGridUtil.roadCenter(
            tileCenter, hexSize, edgeIdx, roadWidth);

        // For diagonal roads (API side 7 and 11) visually move the road downwards by half the
        // stroke width so that the road graphic is centred exactly on the physical edge instead
        // of appearing slightly above it.
        int apiSideTmp = de.uniks.stp25.settletp.util.HexGridUtil.edgeIndexToApiSide(edgeIdx);
        if (apiSideTmp == 7 || apiSideTmp == 11) {
            edgeCenter = edgeCenter.add(0, roadWidth / 2.0);
        }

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

    private void activateRoadPreview() {
        if (roadPreviewActive) {
            throw new IllegalStateException(
                "Road preview is already active – deactivate before reactivating.");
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

        // Remember colour so that reapply can restore previews after rerender
        this.settlementPreviewColor = ownColor.get();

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
                    log.info("REST", "Sending road createBuilding ({},{},{}) side {} action {}", x, y, z, side, action);
                    activeGameService.createBuilding(action,
                        new CreateBuildingDto(x, y, z, side, BuildingEnum.ROAD));

                    /*
                     * Wir warten jetzt, bis der Server die neue Straße bestätigt und sie über
                     * das reguläre Model-Update in der ObservableList erscheint.  Kein
                     * sofortiges („optimistisches“) Zeichnen mehr, damit Position und Farbe erst
                     * gesetzt werden, wenn die Spiel-Logik die tatsächliche Koordinate kennt.
                     */
                    rc.disablePreview();

                    /*
                     * Entferne nur dann den Knoten aus der Scene-Graph, wenn es sich um einen
                     * temporär erzeugten Preview-Hitbox handelt (roadPreviewHitboxes).  Globale
                     * Platzhalter, die bereits im Map-Registry roadComponentsByKey enthalten
                     * sind, müssen im Graph verbleiben, damit sie nach dem Model-Update in eine
                     * sichtbare Straße umgewandelt werden können.  Wird ein solcher Knoten hier
                     * entfernt, verschwindet die Straße dauerhaft.
                     */
                    if (!roadComponentsByKey.containsValue(rc)) {
                        log.debug("Preview", "Removing temporary road preview component {}", rc);
                        boardPane.getChildren().remove(rc);
                    } else {
                        log.debug("Preview", "Keeping global road placeholder component {} for final rendering", rc);
                    }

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

        if (enabled == 0) {
            createRoadHitboxes(ownColor.get());
            enabled = roadPreviewHitboxes.size();
        }
        log.info("Preview", "Road preview enabled on {} hitboxes", enabled);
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

        for (javafx.scene.Node n : boardPane.getChildren()) {
            if (n instanceof RoadComponent rc && !rc.isRoadVisible()) {
                rc.enablePreview(roadPreviewColor);
            }
        }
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

        // keep hitboxes so they can be reused on next activation; just ensure they are invisible
        // and non-interactive until preview mode is re-enabled.
        for (RoadComponent rc : roadPreviewHitboxes) {
            rc.setInteractHandler(null);
            rc.setMouseTransparent(true);
        }

        if (rerender) {
            // Trigger a rerender without the preview visuals so the board state is clean.
            renderBoard();
        }
    }

    /* ------------------------------------------------ road hitboxes for preview -------------------- */
    private void createRoadHitboxes(Color previewColor) {
        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            return;
        }

        double roadWidth = HexTileComponent.strokeWidth(hexSize);
        double roadLen = hexSize;

        // board centering offsets (reuse logic from updateAllPositions)
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (var t : activeGameCache.getTiles()) {
            var pix = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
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

        // occupied edges
        java.util.Set<String> occupied = new java.util.HashSet<>();
        for (Building b : activeGameCache.getBuildings()) {
            if (b.type() == BuildingEnum.ROAD) {
                occupied.add(b.x() + "_" + b.y() + "_" + b.z() + "_" + b.side());
            }
        }

        // ---------------------------------------------------------------------
        // Keys of preview-hitbox placeholders that are already present on the board.
        // We skip these when creating additional hitboxes so no duplicates occur
        // if createRoadHitboxes is invoked multiple times within the same preview
        // session (e.g. after a board re-render).
        // ---------------------------------------------------------------------

        java.util.Set<String> existingPlaceholderKeys = new java.util.HashSet<>();
        for (RoadComponent rcExisting : roadPreviewHitboxes) {
            int[] ud = (int[]) rcExisting.getUserData();
            if (ud != null && ud.length >= 4) {
                existingPlaceholderKeys.add(ud[0] + "_" + ud[1] + "_" + ud[2] + "_" + ud[3]);
            }
        }

        // Deduplicate by pixel centre so each physical road receives only one hitbox.
        java.util.Set<String> pixelDone = new java.util.HashSet<>();

        for (Tile t : activeGameCache.getTiles()) {
            int q = t.x();
            int r = t.z();

            java.util.List<de.uniks.stp25.settletp.util.HexGridUtil.RoadKey> roads =
                de.uniks.stp25.settletp.util.HexGridUtil.enumerateAdjacentRoads(q, r);

            for (de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk : roads) {
                String exactKey = rk.x() + "_" + rk.y() + "_" + rk.z() + "_" + rk.side();
                if (occupied.contains(exactKey) || existingPlaceholderKeys.contains(exactKey)) {
                    continue; // already built or placeholder present
                }

                // Compute layout for this road
                RoadLayout layTmp = computeRoadLayout(rk.x(), rk.y(), rk.z(), rk.side(), hexSize,
                    roadWidth);

                // Skip if another hitbox for same physical edge already created
                String pixKey = Math.round(layTmp.centerX()) + "_" + Math.round(layTmp.centerY());
                if (!pixelDone.add(pixKey)) {
                    continue;
                }

                // Determine orientation based on canonical edge index
                int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.deduceEdgeIndex(
                    rk.side(), rk.x(), rk.y(), rk.z());

                RoadComponent rc = roadProvider.get();
                rc.configureAsHitbox(roadLen, roadWidth,
                    de.uniks.stp25.settletp.util.HexGridUtil.roadOrientationDeg(edgeIdx), false);
                rc.enablePreview(previewColor);

                RoadLayout lay = layTmp;
                rc.setLayoutX(lay.centerX() + offsetX);
                rc.setLayoutY(lay.centerY() + offsetY);

                // (dev label will be added after calculation of sendX/side below)

                /*
                 * The REST API knows only three distinct side values for roads (3, 7, 11), one per
                 * orientation.  A hex however has six edges, i.e. two edges share the same
                 * orientation.  For edge indices 0, 2 and 4 we therefore have to reference the
                 * *neighbour* tile so that the chosen side value matches the internal edge index
                 * expected by the server.
                 *
                 * Example: edgeIdx 4 (west) on tile T is the same physical road as edgeIdx 1 (east)
                 * on the western neighbour tile N.  The canonical representation expected by the
                 * server is (tile N, side 3).  Without this adjustment the road would be placed on
                 * the opposite edge of the original tile, leading to the observed bug where the
                 * preview is shown at the correct location but the confirmed road appears on the
                 * other side.
                 */

                // Bestimme kanonische Repräsentation (siehe deduceEdgeIndex):
                //   – Das lexikographisch kleinere Tile hält die Straße.
                //   – side-Wert ergibt sich aus dem (ggf. angepassten) edgeIdx.

                int sendX, sendY, sendZ, sendEdgeIdx;
                {
                    var axial = new de.uniks.stp25.settletp.util.HexGridUtil.Axial(rk.x(), rk.z());
                    int baseEdge = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToEdgeIndex(
                        rk.side());

                    var neighbour = de.uniks.stp25.settletp.util.HexGridUtil.getNeighbors(axial)
                        .get(baseEdge);
                    int nx = neighbour.q;
                    int nz = neighbour.r;
                    int ny = -nx - nz;

                    int cmp = de.uniks.stp25.settletp.util.HexGridUtil.compareCubeCoords(
                        rk.x(), rk.y(), rk.z(), nx, ny, nz);

                    if (cmp <= 0) {
                        sendX = rk.x();
                        sendY = rk.y();
                        sendZ = rk.z();
                        sendEdgeIdx = baseEdge;
                    } else {
                        sendX = nx;
                        sendY = ny;
                        sendZ = nz;
                        sendEdgeIdx = (baseEdge + 3) % 6;
                    }
                }

                int sendSide = de.uniks.stp25.settletp.util.HexGridUtil.edgeIndexToApiSide(
                    sendEdgeIdx);

                // Note: Earlier versions shifted the reference tile one column west for side 7
                // (NE–SW orientation). This caused a double-shift because the rendering logic
                // already performs that correction when positioning the road on screen.  The
                // result were „teleporting“ roads whose persisted coordinates no longer matched
                // their on-screen preview.  By sending the *unshifted* coordinates here we keep
                // server state and rendering logic in sync.

                rc.setUserData(new int[]{sendX, sendY, sendZ, sendSide});

                if (Constants.DEV_MODE) {
                    rc.setDevText(null); // force re-render with label
                }

                // -------------------------------------------------------------------------
                // DEV-Mode: Render coordinate label for this temporary road hitbox
                // -------------------------------------------------------------------------
                // no dev text for preview hitboxes

                // click handler identical to existing preview ones
                rc.setInteractHandler(evt -> {
                    int[] data = (int[]) rc.getUserData();
                    log.info("REST", "Sending road createBuilding ({},{},{}) side {} action {}", data[0], data[1], data[2], data[3], (currentFoundingAction != null) ? currentFoundingAction : "founding-road-1");
                    activeGameService.createBuilding(
                        (currentFoundingAction != null) ? currentFoundingAction : "founding-road-1",
                        new CreateBuildingDto(data[0], data[1], data[2], data[3],
                            BuildingEnum.ROAD));

                    rc.disablePreview();
                    // Vorschau‐Hitbox aus der Scene entfernen, auf Antwort warten.
                    log.debug("Preview", "Removing temporary road hitbox component {} after click", rc);
                    boardPane.getChildren().remove(rc);
                    deactivateRoadPreview(false);
                    evt.consume();
                });

                roadPreviewHitboxes.add(rc);
                boardPane.getChildren().add(rc);
                // keep global roads behind vertex components – no toFront()
            }
        }
    }

    private void activateSettlementPreview() {
        if (settlementPreviewActive) {
            throw new IllegalStateException(
                "Settlement preview is already active – deactivate before reactivating.");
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
                bc.enablePreview(ownColor.get(), BuildingType.SETTLEMENT, b -> true);
                // on click, place settlement via service and exit preview mode
                bc.setInteractHandler(evt -> {
                    int[] data = (int[]) bc.getUserData();
                    int x = data[0], y = data[1], z = data[2], side = data[3];
                    String action = (currentFoundingAction != null) ? currentFoundingAction :
                        "founding-settlement-1";
                    log.info("Place", "Request settlement ({},{},{}) side {} action {}", x, y, z,
                        side, action);
                    activeGameService.createBuilding(action,
                        new CreateBuildingDto(x, y, z, side, BuildingEnum.SETTLEMENT));

                    /*
                     * Kein optimistisches Zeichnen mehr: Wir warten, bis der Server das neue
                     * Settlement bestätigt und es über das normale Model-Update auf dem Board
                     * erscheint.  Daher nur die Vorschau deaktivieren und aus dem Preview-Modus
                     * aussteigen.
                     */
                    bc.disablePreview();

                    // Alle übrigen Vorschau-Nodes ebenfalls abschalten, damit der Nutzer nicht
                    // versehentlich mehrere Siedlungen auswählt.
                    deactivateSettlementPreview();

                    evt.consume();
                });
                enabled++;
            }
        }

        // Falls noch keine Hitboxen existieren (enabled == 0), erzeugen wir für alle freien
        // Vertex-Positionen temporäre BuildingComponents als Hover-Hitboxen.
        // Placeholder-Komponenten sind bereits dauerhaft vorhanden – kein On-Demand-Erzeugen mehr nötig.
        log.info("Preview", "Settlement preview enabled on {} hitboxes", enabled);
    }

    /**
     * Stellt sicher, dass bereits aktive Settlement-Previews nach einem board-ReRender weiterhin
     * funktionieren.  Fügt fehlende Hover-Handler erneut hinzu.
     */
    private void reapplySettlementPreview() {
        if (!settlementPreviewActive) {
            return;
        }

        for (javafx.scene.Node n : boardPane.getChildren()) {
            if (n instanceof BuildingComponent bc && bc.getBuildingType() == BuildingType.NONE) {
                bc.enablePreview(settlementPreviewColor, BuildingType.SETTLEMENT, b -> true);
            }
        }
    }

    /**
     * Erstellt fehlende Hitbox-Komponenten für jede freie Siedlungs-Position.
     */
    private void createSettlementHitboxes(Color previewColor) {
        // Do not clear existing placeholders – we keep one component per vertex for the whole
        // session. The list acts as registry so we can quickly enable/disable previews.

        double hexSize = geometryService.hexSizeProperty().get();
        double roadWidth = HexTileComponent.strokeWidth(hexSize);

        // Rechne offset wie in updateAllPositions()
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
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

        java.util.Set<String> occupiedVertices = new java.util.HashSet<>();
        for (Building b : activeGameCache.getBuildings()) {
            if (b.type() != BuildingEnum.ROAD) {
                occupiedVertices.add(b.x() + "_" + b.y() + "_" + b.z() + "_" + b.side());
            }
        }

        // Bereits vorhandene Vorschau‐Platzhalter sammeln, um doppelte Instanzen zu verhindern.
        java.util.Set<String> existingPlaceholderKeys = new java.util.HashSet<>();
        for (BuildingComponent placeholder : settlementPreviewHitboxes) {
            int[] ud = (int[]) placeholder.getUserData();
            if (ud != null && ud.length >= 4) {
                existingPlaceholderKeys.add(ud[0] + "_" + ud[1] + "_" + ud[2] + "_" + ud[3]);
            }
        }

        java.util.Set<String> generatedPix = new java.util.HashSet<>();
        double baseSize = hexSize * 0.28;

        for (de.uniks.stp25.settletp.model.Tile t : activeGameCache.getTiles()) {
            int q = t.x();
            int r = t.z();

            java.util.List<de.uniks.stp25.settletp.util.HexGridUtil.VertexKey> nodes =
                de.uniks.stp25.settletp.util.HexGridUtil.enumerateAdjacentVertices(q, r);

            for (de.uniks.stp25.settletp.util.HexGridUtil.VertexKey vk : nodes) {
                String nodeKey = vk.x() + "_" + vk.y() + "_" + vk.z() + "_" + vk.side();

                if (occupiedVertices.contains(nodeKey) || existingPlaceholderKeys.contains(
                    nodeKey)) {
                    continue;
                }

                // Calculate pixel coordinate for this vertex
                javafx.geometry.Point2D centerPix = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
                    new de.uniks.stp25.settletp.util.HexGridUtil.Axial(vk.x(), vk.z()), hexSize);
                int cornerIdx = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToCornerIndex(
                    vk.side());
                javafx.geometry.Point2D[] cornersPix = de.uniks.stp25.settletp.util.HexGridUtil.getHexCorners(
                    centerPix, hexSize);
                javafx.geometry.Point2D cp = cornersPix[cornerIdx];

                String pixKey = Math.round((float) cp.getX()) + "_" + Math.round((float) cp.getY());
                if (!generatedPix.add(pixKey)) {
                    continue; // already created a hitbox for this physical vertex
                }

                // Register placeholder key to prevent duplicates in subsequent tiles
                existingPlaceholderKeys.add(nodeKey);

                BuildingComponent bc = buildingProvider.get();
                // userData before render() so dev label can pick up coordinates
                bc.setUserData(new int[]{vk.x(), vk.y(), vk.z(), vk.side()});
                bc.configureAsHitbox(baseSize, false);

                if (Constants.DEV_MODE) {
                    bc.setDevText(null);
                }

                bc.setLayoutX(cp.getX() + offsetX);
                bc.setLayoutY(cp.getY() + offsetY);

                settlementPreviewHitboxes.add(bc);
                boardPane.getChildren().add(bc);
                // ensure hitbox is above all other board elements so it receives mouse events
                bc.toFront();
            }
        }
    }

    private void deactivateSettlementPreview() {
        if (!settlementPreviewActive) {
            return;
        }
        settlementPreviewActive = false;
        for (javafx.scene.Node n : boardPane.getChildren()) {
            if (n instanceof BuildingComponent bc && bc.getBuildingType() == BuildingType.NONE) {
                // Switch back to plain hitbox state and ensure no preview visuals remain.
                bc.disablePreview();

                // Deactivate any interaction logic that was attached during the preview so the
                // placeholder does not react to clicks while the preview mode is inactive.  The
                // handler will be re-assigned when the next preview gets activated.
                bc.setInteractHandler(null);
                bc.setMouseTransparent(true);
            }
        }

        /*
         * Die Vertex-Hitboxen bleiben nun dauerhaft Bestandteil des Board-Pane. Dadurch können
         * sie für den nächsten Siedlungs-Vorschau-Durchgang wiederverwendet werden und müssen
         * nicht jedes Mal neu erzeugt werden.  Lediglich die temporären Vorschau-Eigenschaften
         * werden abgeschaltet, nicht aber die zugrunde liegenden Nodes entfernt.
         */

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
}