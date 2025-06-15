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
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.dto.CreateBuildingDto;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexGridUtil;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javafx.animation.PauseTransition;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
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

    /* -------------------- Fulib FxFor support -------------------- */
    @javax.inject.Inject
    public org.fulib.fx.constructs.forloop.FxFor fxFor;

    @javax.inject.Inject
    public org.fulib.fx.controller.Subscriber subscriber;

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

    private final java.util.Map<de.uniks.stp25.settletp.model.Tile, HexTileComponent> tileNodes = new HashMap<>();

        // Placeholder components for every vertex of the board. They remain for the whole session
        // and switch their visual state depending on preview or built status.
        private final java.util.List<BuildingComponent> settlementPreviewHitboxes = new java.util.ArrayList<>();

        // Temporary road hitboxes (cannot be merged easily because board has >1 representation per
        // physical edge). These are recreated when road preview is active.
        private final java.util.List<RoadComponent> roadPreviewHitboxes = new java.util.ArrayList<>();

    private javafx.beans.value.ChangeListener<Number> paneSizeListener;

    private double lastBoardPaneW = -1;
    private double lastBoardPaneH = -1;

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

            // Initial components: tiles manual, roads & vertices via FxFor bindings
            updateTileComponents();

            setupRoadFxFor();

            setupVertexFxFor();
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
            log.info("Create", "Vertex building {} at ({},{},{}) side {}", bt, b.x(), b.y(), b.z(), b.side());
            bc.toFront();

            // Ensure lookup map stays up to date so future layout passes reposition this node.
            vertexNodes.put(b, bc);

            // DEV coordinate label is now part of BuildingComponent itself
        }

        // Ensure roads remain on top after vertices were (re)created.
        roadNodes.values().forEach(javafx.scene.Node::toFront);

        // Recalculate the position of all board elements if we added new vertices so that they
        // don’t stick at their default (0,0) location until the next resize event occurs.
        if (anyChange) {
            updateAllPositions();
        }

    }

    /* ----------------------------- Tiles -------------------------------------- */
    private void updateTileComponents() {
        // remove tiles not present anymore
        tileNodes.keySet().removeIf(t -> {
            if (!activeGameCache.getTiles().contains(t)) {
                HexTileComponent ht = tileNodes.get(t);
                boardPane.getChildren().remove(ht);
                return true;
            }
            return false;
        });

        for (de.uniks.stp25.settletp.model.Tile t : activeGameCache.getTiles()) {
            if (!tileNodes.containsKey(t)) {
                HexTileComponent ht = tileComponentProvider.get();
                ht.setTile(t);
                ht.setHexSize(geometryService.hexSizeProperty().get());
                ht.render();
                tileNodes.put(t, ht);
                boardPane.getChildren().add(0, ht); // Tiles at the back
            }
        }

        // Ensure vertex placeholders exist for all free positions (executed once per tile update)
        createSettlementHitboxes(javafx.scene.paint.Color.TRANSPARENT);

        updateAllPositions();
    }

    private void updateAllPositions() {
        if (boardPane.getWidth() <= 0 || boardPane.getHeight() <= 0) {
            return;
        }

        // ------------------------------------------------------------------
        // DEV-Mode: remove old debug labels before relayout
        // ------------------------------------------------------------------
        // External debug labels replaced by component-internal ones
        if (false && de.uniks.stp25.settletp.Constants.DEV_MODE) {
            boardPane.getChildren()
                .removeIf(node -> Boolean.TRUE.equals(node.getProperties().get("devLabel")));
        }

        double hexSize = computeOptimalHexSize();
        geometryService.hexSizeProperty().set(hexSize);

        // calculate offset to center board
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

        // position hex tiles
        tileNodes.forEach((t, node) -> {
            javafx.geometry.Point2D pix = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
                new de.uniks.stp25.settletp.util.HexGridUtil.Axial(t.x(), t.z()), hexSize);
            node.setHexSize(hexSize);
            node.render();
            node.setLayoutX(pix.getX() + offsetX - hexSize);
            node.setLayoutY(pix.getY() + offsetY - hexSize);

            // DEV coordinate label is now part of HexTileComponent itself
        });

        // position roads
        double roadWidth = de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent.strokeWidth(
            hexSize);
        double roadLen = hexSize;
        roadNodes.forEach((b, rc) -> {
            RoadLayout lay = computeRoadLayout(b.x(), b.y(), b.z(), b.side(), hexSize, roadWidth);

            rc.setLength(roadLen);
            rc.setStrokeThickness(roadWidth);
            rc.setOrientationDeg(lay.orientationDeg());
            rc.setLayoutX(lay.centerX() + offsetX);
            rc.setLayoutY(lay.centerY() + offsetY);

            // DEV coordinate label is now part of RoadComponent itself
        });

        // position vertices
        double buildingBase = hexSize * 0.28;
        vertexNodes.forEach((b, bc) -> {
            de.uniks.stp25.settletp.util.HexGridUtil.Axial axial =
                new de.uniks.stp25.settletp.util.HexGridUtil.Axial(b.x(), b.z());
            javafx.geometry.Point2D tileCenter = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
                axial, hexSize);
            int cornerIdx = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToCornerIndex(b.side());
            javafx.geometry.Point2D[] corners = de.uniks.stp25.settletp.util.HexGridUtil.getHexCorners(
                tileCenter, hexSize);
            javafx.geometry.Point2D corner = corners[cornerIdx % 6];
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

        // Ensure roads stay on top of all other board elements.
        roadNodes.values().forEach(javafx.scene.Node::toFront);

        /* -------------------------------------------------------------------
         * DEV-Mode: Show coordinate labels for ALL vertices and edges
         * ------------------------------------------------------------------- */
        // Vollständige Vertex-/Edge-Beschriftung deaktiviert – Labels jetzt nur noch direkt an
        // vorhandenen Building- bzw. Road-Components.
        if (false && de.uniks.stp25.settletp.Constants.DEV_MODE) {
            java.util.Set<String> vertexPix = new java.util.HashSet<>();
            java.util.Set<String> edgePix = new java.util.HashSet<>();

            double devRoadWidth = de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent.strokeWidth(hexSize);

            for (de.uniks.stp25.settletp.model.Tile t : activeGameCache.getTiles()) {
                // corners
                javafx.geometry.Point2D centerPix = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
                    new de.uniks.stp25.settletp.util.HexGridUtil.Axial(t.x(), t.z()), hexSize);
                javafx.geometry.Point2D[] corners = de.uniks.stp25.settletp.util.HexGridUtil.getHexCorners(
                    centerPix, hexSize);

                for (int apiSide : new int[]{0, 2, 4, 6, 8, 10}) {
                    int ci = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToCornerIndex(apiSide);
                    javafx.geometry.Point2D c = corners[ci];
                    double vx = c.getX() + offsetX;
                    double vy = c.getY() + offsetY;
                    String key = Math.round(vx) + "_" + Math.round(vy);
                    if (vertexPix.add(key)) {
                        javafx.scene.control.Label lblV = new javafx.scene.control.Label(
                            String.format("V(%d,%d) s%d", t.x(), t.z(), apiSide));
                        lblV.getProperties().put("devLabel", Boolean.TRUE);
                        lblV.setMouseTransparent(true);
                        lblV.setStyle(
                            "-fx-font-size: 11px; -fx-text-fill: cyan; -fx-background-color: rgba(0,0,0,0.7); -fx-padding: 0 2 0 2;");
                        lblV.applyCss();
                        double lw = lblV.getWidth();
                        double lh = lblV.getHeight();
                        lblV.setLayoutX(vx - lw / 2);
                        lblV.setLayoutY(vy - lh / 2);
                        boardPane.getChildren().add(lblV);
                    }
                }

                // edges
                int yCube = -t.x() - t.z();
                for (int edgeIdx = 0; edgeIdx < 6; edgeIdx++) {
                    int apiSideEdge = de.uniks.stp25.settletp.util.HexGridUtil.edgeIndexToApiSide(edgeIdx);
                    if (apiSideEdge < 0) {
                        continue;
                    }
                    RoadLayout lay = computeRoadLayout(t.x(), yCube, t.z(), apiSideEdge, hexSize, devRoadWidth);
                    double ex = lay.centerX() + offsetX;
                    double ey = lay.centerY() + offsetY;
                    String eKey = Math.round(ex) + "_" + Math.round(ey);
                    if (edgePix.add(eKey)) {
                        javafx.scene.control.Label lblE = new javafx.scene.control.Label(
                            String.format("E(%d,%d) s%d", t.x(), t.z(), apiSideEdge));
                        lblE.getProperties().put("devLabel", Boolean.TRUE);
                        lblE.setMouseTransparent(true);
                        lblE.setStyle(
                            "-fx-font-size: 11px; -fx-text-fill: magenta; -fx-background-color: rgba(0,0,0,0.7); -fx-padding: 0 2 0 2;");
                        lblE.applyCss();
                        double lw = lblE.getWidth();
                        double lh = lblE.getHeight();
                        lblE.setLayoutX(ex - lw / 2);
                        lblE.setLayoutY(ey - lh / 2);
                        boardPane.getChildren().add(lblE);
                    }
                }
            }
        }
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
            && ((BuildingComponent) node).getBuildingType() != de.uniks.stp25.settletp.model.enums.BuildingType.NONE);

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
            log.error("FxFor", "Failed to create vertex binding – falling back to manual render", ex);
            updateVertexComponents();
        }
    }

    /**
     * Configures appearance (shape, colour, visibility flags) of the supplied BuildingComponent so
     * it matches the current state of its underlying Building model instance.
     *
     * Invoked automatically by the FxFor update-callback for every change in the vertices list.
     */
    private void updateVertexRendering(BuildingComponent bc, Building b) {
        if (bc == null || b == null) {
            return;
        }

        // Keep mapping for quick lookup during layout pass
        vertexNodes.put(b, bc);

        // Determine type (settlement or city)
        BuildingType bt = (b.type() == BuildingEnum.CITY) ? BuildingType.CITY : BuildingType.SETTLEMENT;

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

        javafx.scene.paint.Color col = ownerColors.getOrDefault(b.owner(), javafx.scene.paint.Color.GREY);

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
        double roadWidth = de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent.strokeWidth(hexSize);

        int edgeIdx = de.uniks.stp25.settletp.util.HexGridUtil.deduceEdgeIndex(b.side(), b.x(), b.y(), b.z());
        double orientation = de.uniks.stp25.settletp.util.HexGridUtil.roadOrientationDeg(edgeIdx);

        javafx.scene.paint.Color col = ownerColors.getOrDefault(b.owner(), javafx.scene.paint.Color.SIENNA);

        // Configure appearance and bring road to front so it remains visible over other elements.
        rc.configureAsRoad(roadLen, roadWidth, orientation, col);
        rc.toFront();

        // Initial positioning – will also be updated in updateAllPositions() on resize/zoom
        updateSingleRoadPosition(rc, b);
    }

    private void updateSingleRoadPosition(RoadComponent rc, Building b) {
        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            return;
        }
        double roadWidth = de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent.strokeWidth(hexSize);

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
        // Renderer entfällt – Komponenten werden über ObservableLists erzeugt.
        updateTileComponents();
        // roads are handled automatically via FxFor
        updateVertexComponents();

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
     *
     * The calculation is intentionally kept straight-forward and relies exclusively on
     * HexGridUtil’s canonical helpers:
     *   • {@link de.uniks.stp25.settletp.util.HexGridUtil#deduceEdgeIndex(int, int, int, int)} to
     *     determine the unique edge of <em>this</em> tile that the REST-API side value refers to
     *     (no manual coordinate manipulation required).
     *   • {@link de.uniks.stp25.settletp.util.HexGridUtil#roadCenter(javafx.geometry.Point2D, double, int, double)}
     *     and
     *     {@link de.uniks.stp25.settletp.util.HexGridUtil#roadOrientationDeg(int)} to obtain the
     *     exact pixel position and rotation of that edge.
     *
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

        double orientationDeg = de.uniks.stp25.settletp.util.HexGridUtil.roadOrientationDeg(edgeIdx);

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
            throw new IllegalStateException("Road preview is already active – deactivate before reactivating.");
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
                    activeGameService.createBuilding(action,
                        new CreateBuildingDto(x, y, z, side, BuildingEnum.ROAD));

                    /*
                     * Wir warten jetzt, bis der Server die neue Straße bestätigt und sie über
                     * das reguläre Model-Update in der ObservableList erscheint.  Kein
                     * sofortiges („optimistisches“) Zeichnen mehr, damit Position und Farbe erst
                     * gesetzt werden, wenn die Spiel-Logik die tatsächliche Koordinate kennt.
                     */
                    rc.disablePreview();
                    // Entferne temporäre Hitbox aus dem Board, die endgültige Straße kommt
                    // später über das Model-Update herein.
                    boardPane.getChildren().remove(rc);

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

        // remove temporary hitboxes
        roadPreviewHitboxes.forEach(boardPane.getChildren()::remove);
        roadPreviewHitboxes.clear();

        if (rerender) {
            // Trigger a rerender without the preview visuals so the board state is clean.
            renderBoard();
        }
    }

    /* ------------------------------------------------ road hitboxes for preview -------------------- */
    private void createRoadHitboxes(Color previewColor) {
        roadPreviewHitboxes.forEach(boardPane.getChildren()::remove);
        roadPreviewHitboxes.clear();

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

        // Deduplicate by pixel centre to avoid duplicate hitboxes while still allowing border
        // roads whose canonical tile would be outside the map. Using pixel coordinates instead of
        // cube indices guarantees that every physical edge appears genau einmal, unabhängig davon
        // welche der beiden angrenzenden Hex-Koordinaten (oder nur eine) im aktuellen Karten‐
        // Ausschnitt existiert.
        java.util.Set<String> pixelDone = new java.util.HashSet<>();

        for (Tile t : activeGameCache.getTiles()) {
            int x = t.x();
            int y = -x - t.z();
            int z = t.z();

            // Check all six edges so that border roads are always included. edgeIndexToApiSide()
            // maps every internal edge (0-5) to a valid REST-API side (3,7,11). If an edge maps
            // to -1 (should not happen) we simply skip it.
            for (int edgeIdx = 0; edgeIdx < 6; edgeIdx++) {
                int apiSide = de.uniks.stp25.settletp.util.HexGridUtil.edgeIndexToApiSide(edgeIdx);
                if (apiSide < 0) {
                    continue;
                }
                String exactKey = x + "_" + y + "_" + z + "_" + apiSide;
                if (occupied.contains(exactKey)) {
                    continue;
                }

                // canonical key based on edgeIdx to ensure every physical road is unique, including
                // border edges. Two tiles sharing a road use opposite edge indices (edgeIdx and
                // (edgeIdx+3)%6) but lead to the same canonical key.
                RoadLayout layTmp = computeRoadLayout(x, y, z,
                    de.uniks.stp25.settletp.util.HexGridUtil.edgeIndexToApiSide(edgeIdx),
                    hexSize, roadWidth);
                String pixKey = Math.round(layTmp.centerX()) + "_" + Math.round(layTmp.centerY());
                if (!pixelDone.add(pixKey)) {
                    continue; // hitbox for this physical edge already generated
                }

                // create hitbox component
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
                    var axial = new de.uniks.stp25.settletp.util.HexGridUtil.Axial(x, z);
                    var neighbour = de.uniks.stp25.settletp.util.HexGridUtil.getNeighbors(axial)
                        .get(edgeIdx);
                    int nx = neighbour.q;
                    int nz = neighbour.r;
                    int ny = -nx - nz;

                    String a = x + "," + y + "," + z;
                    String b = nx + "," + ny + "," + nz;

                    if (a.compareTo(b) <= 0) {
                        // aktuelles Tile ist kanonisch
                        sendX = x;
                        sendY = y;
                        sendZ = z;
                        sendEdgeIdx = edgeIdx;
                    } else {
                        // Nachbar-Tile ist kanonisch – verwende Opposite Edge
                        sendX = nx;
                        sendY = ny;
                        sendZ = nz;
                        sendEdgeIdx = (edgeIdx + 3) % 6;
                    }
                }

                int sendSide = de.uniks.stp25.settletp.util.HexGridUtil.edgeIndexToApiSide(sendEdgeIdx);

                // Note: Earlier versions shifted the reference tile one column west for side 7
                // (NE–SW orientation). This caused a double-shift because the rendering logic
                // already performs that correction when positioning the road on screen.  The
                // result were „teleporting“ roads whose persisted coordinates no longer matched
                // their on-screen preview.  By sending the *unshifted* coordinates here we keep
                // server state and rendering logic in sync.

                rc.setUserData(new int[]{sendX, sendY, sendZ, sendSide});

                // -------------------------------------------------------------------------
                // DEV-Mode: Render coordinate label for this temporary road hitbox
                // -------------------------------------------------------------------------
                // no dev text for preview hitboxes

                // click handler identical to existing preview ones
                rc.setInteractHandler(evt -> {
                    int[] data = (int[]) rc.getUserData();
                    activeGameService.createBuilding(
                        (currentFoundingAction != null) ? currentFoundingAction : "founding-road-1",
                        new CreateBuildingDto(data[0], data[1], data[2], data[3],
                            BuildingEnum.ROAD));

                    rc.disablePreview();
                    // Vorschau‐Hitbox aus der Scene entfernen, auf Antwort warten.
                    boardPane.getChildren().remove(rc);
                    deactivateRoadPreview(false);
                    evt.consume();
                });

                roadPreviewHitboxes.add(rc);
                boardPane.getChildren().add(rc);
            }
        }
    }

    private void activateSettlementPreview() {
        if (settlementPreviewActive) {
            throw new IllegalStateException("Settlement preview is already active – deactivate before reactivating.");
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
                bc.enablePreview(settlementPreviewColor, BuildingType.SETTLEMENT);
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
            javafx.geometry.Point2D centerPix = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
                new de.uniks.stp25.settletp.util.HexGridUtil.Axial(t.x(), t.z()), hexSize);
            javafx.geometry.Point2D[] corners = de.uniks.stp25.settletp.util.HexGridUtil.getHexCorners(
                centerPix, hexSize);
            // Wir betrachten ausschließlich die beiden zulässigen REST-API-Sides 0 und 6.
            for (int apiSide : new int[]{0, 6}) {
                int cornerIdx = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToCornerIndex(apiSide);

                String key = t.x() + "_" + (-t.x() - t.z()) + "_" + t.z() + "_" + apiSide;
                String pixKey = Math.round((float) corners[cornerIdx].getX()) + "_" + Math.round(
                    (float) corners[cornerIdx].getY());
                if (occupiedVertices.contains(key) || generatedPix.contains(pixKey)
                    || existingPlaceholderKeys.contains(key)) {
                    continue;
                }
                generatedPix.add(pixKey);
                existingPlaceholderKeys.add(key);

                BuildingComponent bc = buildingProvider.get();
                bc.configureAsHitbox(baseSize, false);
                bc.setUserData(new int[]{t.x(), -t.x() - t.z(), t.z(), apiSide});

                // no dev text for preview hitboxes

                // Interact-Handler wird erst gesetzt, wenn der Preview-Modus aktiviert ist.
                javafx.geometry.Point2D cp = corners[cornerIdx];
                bc.setLayoutX(cp.getX() + offsetX);
                bc.setLayoutY(cp.getY() + offsetY);
                settlementPreviewHitboxes.add(bc);
                boardPane.getChildren().add(bc);

                // --------------------------------------------------------------------------
                // DEV-Mode: Render coordinate label for this temporary settlement hitbox
                // --------------------------------------------------------------------------
                // DEV label handled inside component now – external label removed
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