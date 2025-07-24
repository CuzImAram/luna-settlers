package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.BoardOffsetUtil;
import de.uniks.stp25.settletp.util.ControllerUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import de.uniks.stp25.settletp.util.HexTopologyUtil;
import java.util.Collection;
import java.util.function.Predicate;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.event.EventHandler;
import javafx.geometry.Point2D;
import javafx.scene.Parent;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeType;
import javax.inject.Inject;
import org.fulib.fx.annotation.param.Param;

/**
 * General component representing a vertex building: either NONE (placeholder), SETTLEMENT or CITY.
 * Always clickable via visible hitbox. Subclasses can preset the type, or callers set it
 * explicitly.
 */
@org.fulib.fx.annotation.controller.Component
public class BuildingComponent extends BoardElementComponent {

    public static final AppLogger log = AppLogger.of(BuildingComponent.class);
    private static final boolean EXTERNAL_POSITIONING = true;
    private BuildingType type = BuildingType.NONE;
    private double baseSize = 8;

    /* --- visualisation flags -------------------------------------------------------------- */
    private boolean showHitbox = false;
    private boolean showBuilding = false;
    private boolean previewEnabled = false;
    private Color previewColor = Color.DARKGRAY;
    private BuildingType previewType = BuildingType.NONE;

    private BuildingType originalType = BuildingType.NONE;
    private boolean originalShowBuilding = false;
    private Color originalBuildingColor = Color.BEIGE;
    private boolean originalShowHitbox = false;
    private Predicate<Building> previewPredicate = b -> true;
    private Color buildingColor = Color.BEIGE;
    private EventHandler<MouseEvent> interactHandler;

    private Circle hitboxCircle;
    private ImageView buildingImageView;
    private final ChangeListener<Number> sizeListener = (obs, o, n) -> updatePosition();
    private boolean listenersAttached = false;

    @Param("building")
    public Building building;

    @Inject
    BoardGeometryService geometryService;
    @Inject
    ActiveGameCache activeGameCache;

    @Inject
    public BuildingComponent() {
        // Only count actual painted shapes for mouse pick, not the full bounding box
        setPickOnBounds(false);

        // Ensure all vertex buildings (settlements, cities, outposts …) are rendered
        // ABOVE any adjacent roads/hyperlanes by default.  We achieve this with the
        // viewOrder property which is evaluated by JavaFX before the child-list order:
        //  – Nodes with a LOWER viewOrder value are rendered ON TOP of nodes with a
        //    higher value.
        // Setting a small negative value guarantees that buildings stay in front even
        // if other components call `toFront()` later (e.g. during road previews).
        setViewOrder(-1.0);
    }

    /* --------------------------------------------------- public API ----------------------- */

    public void setBuildingType(BuildingType t) {
        this.type = t;
    }

    public void setBaseSize(double s) {
        this.baseSize = s;
    }

    public void setShowHitbox(boolean show) {
        this.showHitbox = show;
    }

    /**
     * Register an EventHandler that will be invoked when the user clicks the hitbox. Replaces any
     * previous handler.
     */
    public void setInteractHandler(
        EventHandler<MouseEvent> handler) {
        this.interactHandler = handler;
        if (hitboxCircle != null) {
            hitboxCircle.setOnMouseClicked(event -> {
                if (interactHandler != null) {
                    interactHandler.handle(event);
                }
                event.consume();
            });
        }
    }

    public void setShowBuilding(boolean show) {
        this.showBuilding = show;
    }

    /* ------------------------------------------------ unified state API (for refactored controller) ------------------- */

    /**
     * Shows this component as an empty vertex hitbox without any building visuals.
     */
    public void showEmptyHitbox() {
        configureAsHitbox(baseSize, false);
    }

    /**
     * Shows a coloured preview of a potential building (settlement / city) while the mouse hovers
     * over the vertex.
     */
    public void showPreview(Color color, BuildingType type) {
        enablePreview(color, type);
    }

    /**
     * Switches this component into its final, built state.
     */
    public void showBuilt(BuildingType type, Color color) {
        configureAsBuilding(type, baseSize, color);
    }

    /**
     * Disable all mouse interaction for this component.
     */
    public void disableInteraction() {
        setInteractHandler(null);
        setMouseTransparent(true);
    }

    /**
     * Enable mouse interaction using the supplied click handler.
     */
    public void enableInteraction(
        EventHandler<MouseEvent> handler) {
        setInteractHandler(handler);
        setMouseTransparent(false);
    }

    /**
     * Returns {@code true} if no building (settlement or city) has yet been placed on this
     * component.
     */
    public boolean isEmpty() {
        return type == BuildingType.NONE && !showBuilding;
    }

    /**
     * Returns {@code true} if this component is currently displaying a preview.
     */
    public boolean isInPreview() {
        return previewEnabled;
    }

    /* ------------------------------------------------ convenience API ------------------- */

    /**
     * Quick configuration for a plain vertex hitbox (no visible building yet).
     */
    public void configureAsHitbox(double baseSize, boolean showOutline) {
        setBuildingType(BuildingType.NONE);
        setBaseSize(baseSize);
        setShowBuilding(false);
        setShowHitbox(showOutline);
        render();
    }

    /**
     * Configure this component as an already placed building (settlement or city).
     */
    public void configureAsBuilding(BuildingType type,
        double baseSize,
        Color playerColor) {
        setBuildingType(type);
        setBaseSize(baseSize);
        this.buildingColor = (playerColor != null) ? playerColor : Color.BEIGE;
        setShowBuilding(true);
        setShowHitbox(false);
        render();
    }

    @Override
    public void render() {
        if (hitboxCircle == null) {
            hitboxCircle = new Circle();
            hitboxCircle.setCenterX(0);
            hitboxCircle.setCenterY(0);
            hitboxCircle.setManaged(false);
            hitboxCircle.setFill(Color.TRANSPARENT);
            // attach click handler to hitbox shape directly so only its area is clickable
            hitboxCircle.setOnMouseClicked(event -> {
                if (interactHandler != null) {
                    interactHandler.handle(event);
                }
                event.consume();
            });
            getChildren().add(hitboxCircle);
        }

        if (buildingImageView == null) {
            buildingImageView = new ImageView();
            buildingImageView.setPreserveRatio(true);
            buildingImageView.setMouseTransparent(true);
            buildingImageView.setManaged(false);
            getChildren().addFirst(buildingImageView); // unter Hitbox
        }

        hitboxCircle.setRadius(baseSize);
        if (showHitbox && !showBuilding) {
            hitboxCircle.setStroke(Color.WHITE);
            hitboxCircle.setStrokeWidth(3.5);
            hitboxCircle.setStrokeType(StrokeType.INSIDE);
            hitboxCircle.setOpacity(0.8);
        } else {
            hitboxCircle.setStroke(Color.TRANSPARENT);
        }

        if (showBuilding && type != BuildingType.NONE) {
            Image baseImg = FigureTextures.forType(type);
            if (baseImg != null) {
                Image tinted = ControllerUtil.tintImage(baseImg, buildingColor);
                double sizeFactor = (type == BuildingType.CITY) ? 1.8 : 1.3;
                double size = baseSize * sizeFactor * 2;
                buildingImageView.setImage(tinted);
                buildingImageView.setFitWidth(size);
                buildingImageView.setFitHeight(size);
                buildingImageView.setTranslateX(-size / 2);
                buildingImageView.setTranslateY(-size / 2);
                buildingImageView.setVisible(true);
            }
        } else {
            buildingImageView.setVisible(false);
        }

        hitboxCircle.toFront();

        // Pref size for layout centre – needs to cover bigger of hitbox or image
        double pref = baseSize * 2;
        if (showBuilding && type != BuildingType.NONE) {
            double sizeFactor = (type == BuildingType.CITY) ? 1.8 : 1.3;
            pref = Math.max(pref, baseSize * sizeFactor * 2);
        }
        setPrefSize(pref, pref);

        // Reattach preview handlers after rendering to keep hover behavior active
        if (previewEnabled) {
            attachPreviewHandlers();
        }

        Platform.runLater(this::updatePosition);

        // -------- auto-relay out based on pane/hexSize ----------------------------------
        updatePosition();
        attachListenersIfNeeded();
    }

    /* ------------------------------------------------ preview API ------------------------- */

    /**
     * Shows the given building type in the given colour while the mouse hovers, but only if
     * predicate.apply(building) is true.
     *
     * @param color     Colour used for the preview tint (maybe {@code null} for default)
     * @param type      Building type that should be previewed (settlement, city, …)
     * @param predicate Predicate that receives this component's {@link #building} reference and
     *                  returns {@code true} if the preview is allowed or {@code false} otherwise.
     */
    public void enablePreview(Color color,
        BuildingType type,
        Predicate<Building> predicate) {
        this.previewEnabled = true;
        this.previewColor = color != null ? color : Color.DARKGRAY;
        this.previewType = type;
        this.previewPredicate = predicate != null ? predicate : b -> true;

        this.originalType = this.type;
        this.originalShowBuilding = this.showBuilding;
        this.originalBuildingColor = this.buildingColor;
        this.originalShowHitbox = this.showHitbox;

        attachPreviewHandlers();
        javafx.application.Platform.runLater(this::toFront);
        setMouseTransparent(false);
    }

    /**
     * Backwards-compatibility overload that always shows the preview (previous behaviour).
     */
    public void enablePreview(Color color, BuildingType type) {
        enablePreview(color, type, b -> true);
    }

    /**
     * Disables the hover preview and reverts to the original hitbox state.
     */
    public void disablePreview() {
        this.previewEnabled = false;
        detachPreviewHandlers();
        if (originalShowBuilding) {
            configureAsBuilding(originalType, baseSize, originalBuildingColor);
        } else {
            configureAsHitbox(baseSize, originalShowHitbox);
        }

        setMouseTransparent(true);
    }

    /**
     * Registers hover handlers on the component itself so they survive render() when the hit-box is
     * rebuilt.
     */
    private void attachPreviewHandlers() {
        if (getOnMouseEntered() == null) {
            setOnMouseEntered(e -> {
                if (previewEnabled && (previewPredicate == null || previewPredicate.test(
                    building))) {
                    configureAsBuilding(previewType, baseSize, previewColor);
                }
            });
            setOnMouseExited(e -> {
                if (previewEnabled) {
                    if (originalShowBuilding) {
                        configureAsBuilding(originalType, baseSize, originalBuildingColor);
                    } else {
                        configureAsHitbox(baseSize, originalShowHitbox);
                    }
                }
            });
        }
    }

    private void detachPreviewHandlers() {
        setOnMouseEntered(null);
        setOnMouseExited(null);
    }

    /* --------------------------------------------------- public cleanup API ------------------- */
    public void destroy() {
        // Detach preview hovers
        detachPreviewHandlers();

        // Remove dynamic size listeners
        if (geometryService != null) {
            geometryService.hexSizeProperty().removeListener(sizeListener);
        }

        // Remove listeners from current parent pane (if any)
        if (getParent() instanceof javafx.scene.layout.Pane pane) {
            pane.widthProperty().removeListener(sizeListener);
            pane.heightProperty().removeListener(sizeListener);
        }

    }

    /* --------------------------------------------------- internal relay out logic ------------- */
    private void attachListenersIfNeeded() {
        if (EXTERNAL_POSITIONING) {
            return;
        }
        if (listenersAttached) {
            return;
        }
        listenersAttached = true;

        // React to global hex-size changes
        if (geometryService != null) {
            geometryService.hexSizeProperty().addListener(sizeListener);
        }

        // React to parent pane resize once this component is added to the scene graph
        parentProperty().addListener((obs, oldParent, newParent) -> {
            if (oldParent instanceof javafx.scene.layout.Pane op) {
                op.widthProperty().removeListener(sizeListener);
                op.heightProperty().removeListener(sizeListener);
            }
            if (newParent instanceof javafx.scene.layout.Pane np) {
                np.widthProperty().addListener(sizeListener);
                np.heightProperty().addListener(sizeListener);
                updatePosition();
            }
        });

        if (getParent() instanceof javafx.scene.layout.Pane pane) {
            pane.widthProperty().addListener(sizeListener);
            pane.heightProperty().addListener(sizeListener);
        }
    }

    private void updatePosition() {
        if (EXTERNAL_POSITIONING) {
            // Positioning is handled by the controller – avoid conflicting calculations.
            return;
        }
        if (building == null || geometryService == null) {
            return;
        }

        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            return;
        }

        Parent parentNode = getParent();
        if (!(parentNode instanceof Pane pane)) {
            return; // cannot position without pane metrics
        }

        // Determine board bounding box to calculate centering offset
        Point2D offset = BoardOffsetUtil.computeOffsets(getTiles(),
            hexSize,
            pane.getWidth(),
            pane.getHeight());
        double offsetX = offset.getX();
        double offsetY = offset.getY();

        // Calculate specific vertex position
        Axial axial =
            new Axial(building.x(), building.z());
        Point2D tileCenter = HexCoordUtil.axialToPixel(
            axial, hexSize);
        int cornerIdx = HexTopologyUtil.apiSideToCornerIndex(
            building.side());
        Point2D cp = HexCoordUtil.getHexCorners(
            tileCenter, hexSize)[cornerIdx % 6];

        setLayoutX(cp.getX() + offsetX);
        setLayoutY(cp.getY() + offsetY);
    }

    private Collection<Tile> getTiles() {
        Collection<Tile> tileCollection;
        if (activeGameCache != null && activeGameCache.getTiles() != null
            && !activeGameCache.getTiles().isEmpty()) {
            tileCollection = activeGameCache.getTiles();
        } else {
            // Fallback: generate coordinates for standard radius board
            java.util.List<Tile> tmp = new java.util.ArrayList<>();
            int radius = BoardGeometryService.BOARD_RADIUS;
            for (int q = -radius; q <= radius; q++) {
                for (int r = -radius; r <= radius; r++) {
                    int z = -q - r;
                    if (Math.abs(z) > radius) {
                        continue;
                    }
                    tmp.add(new Tile(q, 0, z, null, 0));
                }
            }
            tileCollection = tmp;
        }
        return tileCollection;
    }
}
