package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.ControllerUtil;
import java.util.concurrent.atomic.AtomicInteger;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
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
    public static final AtomicInteger INSTANCE_COUNTER = new AtomicInteger(0);

    /**
     * When set to {@code true} the component expects its layoutX / layoutY to be calculated and
     * maintained by the surrounding
     * {@link de.uniks.stp25.settletp.controller.ingame.InGameController}. In that mode all internal
     * auto-relayout logic is disabled to avoid two independent positioning calculations that could
     * diverge and cause the preview to appear a few pixels off from the final position.
     */
    private static final boolean EXTERNAL_POSITIONING = true;

    private BuildingType type = BuildingType.NONE;

    /**
     * Radius of the hitbox / settlement in pixels (for city this value is scaled).
     */
    private double baseSize = 8;

    /* --- visualisation flags -------------------------------------------------------------- */

    /**
     * If {@code true} a subtle white outline of the hitbox is rendered so the user knows the
     * component is interactive.
     */
    private boolean showHitbox = false;

    /**
     * If {@code true} the actual building (settlement or city) is drawn; otherwise it's hidden.
     */
    private boolean showBuilding = false;

    private Node hitboxShape;     // circle that is always present (for picking & optional outline)
    private Node buildingShape;   // circle or rectangle – only present if showBuilding == true

    private boolean previewEnabled = false;
    private Color previewColor = Color.DARKGRAY;
    private BuildingType previewType = BuildingType.NONE;
    private boolean showHitboxOriginal = false;

    // -------------------------------------------------------------------------
    // Fields to remember the visual state that existed before a preview gets
    // activated so the component can be restored afterwards (important for the
    // new City-upgrade preview that is shown on top of an already built
    // settlement).  They are populated in {@link #enablePreview(Color,
    // BuildingType, java.util.function.Predicate)} and used in
    // {@link #disablePreview()} as well as the hover exit handler.
    // -------------------------------------------------------------------------
    private BuildingType originalType = BuildingType.NONE;
    private boolean originalShowBuilding = false;
    private Color originalBuildingColor = Color.BEIGE;
    private boolean originalShowHitbox = false;

    /**
     * Predicate that decides whether the preview should be shown for the coordinates of this
     * component.  The predicate receives the associated {@link #building} instance so callers can
     * inspect its x / y / z / side values.  By default the predicate always returns {@code true}
     * which means the preview is shown unconditionally – callers may supply a custom predicate to
     * suppress the preview for logically impossible placements.
     */
    private java.util.function.Predicate<de.uniks.stp25.settletp.model.Building> previewPredicate =
        b -> true;

    // Preparation for fxFor: model reference injected via @Param so the component can determine
    // its own position and appearance without requiring an external renderer.
    @Param("building")
    public Building building;

    /**
     * Fill colour used to visualise this building when {@link #showBuilding} is enabled. The colour
     * is injected by the board renderer based on the owning player's colour.
     */
    private Color buildingColor = Color.BEIGE;

    /**
     * Interaction handler supplied by API user
     */
    private javafx.event.EventHandler<javafx.scene.input.MouseEvent> interactHandler;

    /* -------------------------------------------------- DEV support ---------------------- */
    /**
     * Optional developer label that shows the logical coordinates of this vertex directly on the
     * component so it automatically follows any re-positioning on screen.  This replaces the
     * previous approach where {@code InGameController} created standalone label nodes on the board
     * pane that had to be updated manually.
     */
    private javafx.scene.control.Label devLabel;

    /**
     * Text displayed inside the developer label. If {@code null} a default text is generated from
     * the associated {@link #building} model instance when available.
     */
    private String devText;

    /* -------------------------------- DEV tooltip support --------------------------- */
    private javafx.scene.control.Tooltip devTooltip;

    /* ------------------------------------------------ geometry helpers --------------------- */

    @javax.inject.Inject
    de.uniks.stp25.settletp.services.BoardGeometryService geometryService;

    @javax.inject.Inject
    de.uniks.stp25.settletp.model.cache.ActiveGameCache activeGameCache;

    /**
     * Listeners that trigger a re-layout whenever the underlying Pane is resized or the global
     * hexSize changes.  They are attached lazily once the component is added to a parent.
     */
    private final javafx.beans.value.ChangeListener<Number> sizeListener = (obs, o, n) -> {
        updatePosition();
    };

    private boolean listenersAttached = false;

    /**
     * Sets / overrides the text that should be shown in the developer coordinate label. Passing
     * {@code null} disables the label for this component.
     */
    public void setDevText(String text) {
        this.devText = text;
        // Re-render so the new text becomes visible immediately (also for plain hitboxes)
        if (de.uniks.stp25.settletp.Constants.DEV_MODE) {
            render();
        }
    }

    @Inject
    public BuildingComponent() {
        log.info("Create", "Creating Building Component with id {}",
            INSTANCE_COUNTER.incrementAndGet());
        // Only count actual painted shapes for mouse pick, not the full bounding box
        setPickOnBounds(false);
    }

    /* --------------------------------------------------- public API ----------------------- */

    public void setBuildingType(BuildingType t) {
        this.type = t;
    }

    public BuildingType getBuildingType() {
        return type;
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
        javafx.event.EventHandler<javafx.scene.input.MouseEvent> handler) {
        this.interactHandler = handler;
        // Re-render so that the new handler gets attached to the (potentially newly created)
        // hitbox shape.  Without this, handlers set *after* the last render call (e.g. by
        // InGameController's preview setup) would never be invoked.
        render();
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
        javafx.event.EventHandler<javafx.scene.input.MouseEvent> handler) {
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
        log.debug("Config", "configureAsHitbox baseSize {} outline {}", baseSize, showOutline);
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
        log.debug("Config", "configureAsBuilding type {} baseSize {} color {}", type, baseSize,
            playerColor);
        setBuildingType(type);
        setBaseSize(baseSize);
        this.buildingColor = (playerColor != null) ? playerColor : Color.BEIGE;
        setShowBuilding(true);
        setShowHitbox(false);
        render();
    }

    /**
     * Convenience overload preserving previous behaviour.
     */
    public void configureAsBuilding(BuildingType type, double baseSize) {
        configureAsBuilding(type, baseSize, null);
    }

    @Override
    public void render() {
        getChildren().clear();

        /* ------------------------------------------------ hitbox ------------------------- */
        Circle hitbox = new Circle(baseSize);
        // Place circle such that its centre is exactly at (0,0) of component
        // keep circle centered at component origin
        hitbox.setCenterX(0);
        hitbox.setCenterY(0);
        hitbox.setManaged(false);
        hitbox.setFill(Color.TRANSPARENT);
        if (showHitbox && !showBuilding) {
            hitbox.setStroke(Color.WHITE);
            hitbox.setStrokeWidth(3.5);
            hitbox.setStrokeType(StrokeType.INSIDE);
            hitbox.setOpacity(0.8);
        } else {
            // keep for picking but make invisible
            hitbox.setStroke(Color.TRANSPARENT);
        }
        // StackPane will center; keep managed true
        hitboxShape = hitbox;

        /* ------------------------------------------------ building visuals --------------- */
        if (showBuilding && type != BuildingType.NONE) {
            Image baseImg = FigureTextures.forType(type);
            if (baseImg != null) {
                Image tinted = ControllerUtil.tintImage(baseImg, buildingColor);

                double sizeFactor = (type == BuildingType.CITY) ? 1.8 : 1.3;
                double size = baseSize * sizeFactor * 2; // baseSize is radius (diameter)

                ImageView iv = new ImageView(tinted);
                iv.setPreserveRatio(true);
                iv.setFitWidth(size);
                iv.setFitHeight(size);
                iv.setTranslateX(-size / 2);
                iv.setTranslateY(-size / 2);
                iv.setMouseTransparent(true);
                iv.setManaged(false);
                buildingShape = iv;
                getChildren().add(buildingShape);
            }
        }

        // Add hitbox last so outline is visible on top of any building graphic
        getChildren().add(hitboxShape);

        // ensure hitbox is on top for interaction but remain invisible when building present
        hitboxShape.toFront();

        // Pref size for layout centre – needs to cover bigger of hitbox or image
        double pref = baseSize * 2;
        if (showBuilding && type != BuildingType.NONE) {
            double sizeFactor = (type == BuildingType.CITY) ? 1.8 : 1.3;
            pref = Math.max(pref, baseSize * sizeFactor * 2);
        }
        setPrefSize(pref, pref);

        // attach click handler to hitbox shape directly so only its area is clickable
        // Delegate click to external handler if provided
        hitbox.setOnMouseClicked(event -> {
            if (interactHandler != null) {
                interactHandler.handle(event);
            }
            event.consume();
        });
        // Reattach preview handlers after rendering to keep hover behavior active
        if (previewEnabled) {
            attachPreviewHandlers();
        }

        // After visuals and preferred size have potentially changed, realign the component so its
        // centre still matches the vertex coordinates.  This is important when switching from an
        // empty hitbox to a placed settlement/city where the preferred size increases.
        Platform.runLater(this::updatePosition);

        /* -------------------------- DEV coordinate label ------------------------------ */
        if (de.uniks.stp25.settletp.Constants.DEV_MODE) {
            // Determine text – use explicit override first, otherwise derive from model
            String txt = devText;
            if (txt == null) {
                if (building != null) {
                    txt = String.format("V(%d,%d) s%d", building.x(), building.z(),
                        building.side());
                } else {
                    // Attempt to derive coordinates from userData (int[]{x,y,z,side}) if present
                    Object ud = getUserData();
                    if (ud instanceof int[] data && data.length >= 4) {
                        txt = String.format("V(%d,%d) s%d", data[0], data[2], data[3]);
                    }
                }
            }

            if (txt != null) {
                if (devLabel == null) {
                    devLabel = new javafx.scene.control.Label();
                    devLabel.setMouseTransparent(true);
                    devLabel.setManaged(false);
                    devLabel.setStyle(
                        "-fx-font-size: 12px; -fx-text-fill: white; -fx-background-color: rgba(0,0,0,0.7); -fx-padding: 0 2 0 2;");
                    // keep on top of child stack so it is visible
                    getChildren().add(devLabel);
                }
                devLabel.setText(txt);

                // Center the label on the component origin (0/0) after CSS was applied so width
                // and height are known.
                devLabel.applyCss();
                double lw = devLabel.getWidth();
                double lh = devLabel.getHeight();
                devLabel.setTranslateX(-lw / 2);
                devLabel.setTranslateY(-lh / 2);
                devLabel.toFront();
            } else {
                // Explicitly no label requested – remove if present
                if (devLabel != null) {
                    getChildren().remove(devLabel);
                    devLabel = null;
                }
            }

            /* -------------------------- DEV hover tooltip ------------------------------ */
            // Build coordinate string for tooltip (same as label text but full cube coords)
            String tooltipText;
            if (building != null) {
                tooltipText = String.format("(%d,%d,%d) side %d", building.x(), building.y(),
                    building.z(), building.side());
            } else {
                Object ud = getUserData();
                if (ud instanceof int[] d && d.length >= 4) {
                    tooltipText = String.format("(%d,%d,%d) side %d", d[0], d[1], d[2], d[3]);
                } else {
                    tooltipText = "Koordinaten nicht verfügbar";
                }
            }

            if (devTooltip == null) {
                devTooltip = new Tooltip(tooltipText);
                devTooltip.setShowDelay(javafx.util.Duration.millis(50));
                Tooltip.install(this, devTooltip);
            } else {
                devTooltip.setText(tooltipText);
            }
        } else {
            // Dev mode disabled – ensure no leftover label
            if (devLabel != null) {
                getChildren().remove(devLabel);
                devLabel = null;
            }

            if (devTooltip != null) {
                Tooltip.uninstall(this, devTooltip);
                devTooltip = null;
            }

        }

        // -------- auto-relayout based on pane/hexSize ----------------------------------
        updatePosition();
        attachListenersIfNeeded();
    }

    /* ------------------------------------------------ preview API ------------------------- */

    /**
     * Enables a hover preview that temporarily shows the building in the given color when the mouse
     * pointer moves over the hitbox. Only has an effect if this component is currently configured
     * as a hitbox (no building visible).
     */
    /**
     * Enables a hover preview that temporarily shows the building in the given colour when the
     * mouse pointer moves over the hitbox.  The preview will only be displayed if the supplied
     * {@code predicate} evaluates to {@code true} for the coordinates (building model) represented
     * by this component.  This allows callers to filter out logically impossible placements by
     * providing their own validation logic.
     *
     * @param color     Colour used for the preview tint (may be {@code null} for default)
     * @param type      Building type that should be previewed (settlement, city, …)
     * @param predicate Predicate that receives this component's {@link #building} reference and
     *                  returns {@code true} if the preview is allowed or {@code false} otherwise.
     */
    public void enablePreview(Color color,
        BuildingType type,
        java.util.function.Predicate<de.uniks.stp25.settletp.model.Building> predicate) {
        log.debug("Preview", "enablePreview color {} type {}", color, type);
        this.previewEnabled = true;
        this.previewColor = color != null ? color : Color.DARKGRAY;
        this.previewType = type;
        this.previewPredicate = predicate != null ? predicate : b -> true;

        // Remember current visual configuration so we can restore it once the
        // preview ends. This is crucial for the city-upgrade preview where a
        // preview is rendered on top of an already existing settlement.
        this.originalType = this.type;
        this.originalShowBuilding = this.showBuilding;
        this.originalBuildingColor = this.buildingColor;
        this.originalShowHitbox = this.showHitbox;

        attachPreviewHandlers();
        // ensure preview is rendered above existing nodes – delay move until current iteration
        // over parent children list (if any) is finished to avoid ConcurrentModificationException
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
        log.debug("Preview", "disablePreview on component {}", this);
        this.previewEnabled = false;
        detachPreviewHandlers();

        // Restore the original visual configuration captured at the start of
        // the preview so the component seamlessly returns to its pre-preview
        // appearance (settlement, city or plain hitbox).
        if (originalShowBuilding) {
            configureAsBuilding(originalType, baseSize, originalBuildingColor);
        } else {
            configureAsHitbox(baseSize, originalShowHitbox);
        }

        setMouseTransparent(true);
    }

    /**
     * Attach the hover handlers that render the preview image when the mouse pointer moves over
     * this component.  The handlers are registered on the component itself instead of the
     * (re-created) hitbox shape so they remain intact even when {@link #render()} is called and the
     * hitbox gets replaced.  This avoids the situation where the handlers silently disappear after
     * the first hover event (because they were attached to the old hitbox instance).
     */
    private void attachPreviewHandlers() {
        if (getOnMouseEntered() == null) {
            setOnMouseEntered(e -> {
                // Show a coloured building preview only if preview mode is active *and* the
                // caller-supplied predicate approves the coordinates represented by this
                // component.  The predicate is evaluated every time the mouse enters so that
                // changes in the game state (e.g. a newly placed neighbouring settlement)
                // immediately take effect without requiring a full preview refresh.
                if (previewEnabled && (previewPredicate == null || previewPredicate.test(building))) {
                    configureAsBuilding(previewType, baseSize, previewColor);
                }
            });
            setOnMouseExited(e -> {
                if (previewEnabled) {
                    // Revert to the visual state that was present before the
                    // preview was shown.  For regular settlement previews this
                    // means the plain hitbox; for city-upgrade previews it
                    // restores the existing settlement graphic so the board
                    // does not appear to "lose" the settlement when the mouse
                    // leaves the vertex.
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

    /**
     * Releases all listeners and handlers that were registered by this component so the instance
     * can be garbage-collected once it is removed from the scene graph. Must be invoked by the
     * owning controller when a game is left and the board is torn down.
     */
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

        // No further action required – any remaining lambda listeners refer only to this instance
        // and therefore do not prevent it from being collected once the node is removed from the
        // scene graph.
    }

    /* --------------------------------------------------- internal relayout logic ------------- */

    private void attachListenersIfNeeded() {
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

        javafx.scene.Parent parentNode = getParent();
        if (!(parentNode instanceof javafx.scene.layout.Pane pane)) {
            return; // cannot position without pane metrics
        }

        // Determine board bounding box to calculate centering offset
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;

        java.util.Collection<de.uniks.stp25.settletp.model.Tile> tileCollection;
        if (activeGameCache != null && activeGameCache.getTiles() != null
            && !activeGameCache.getTiles().isEmpty()) {
            tileCollection = activeGameCache.getTiles();
        } else {
            // Fallback: generate coordinates for standard radius board
            java.util.List<de.uniks.stp25.settletp.model.Tile> tmp = new java.util.ArrayList<>();
            int radius = de.uniks.stp25.settletp.services.BoardGeometryService.BOARD_RADIUS;
            for (int q = -radius; q <= radius; q++) {
                for (int r = -radius; r <= radius; r++) {
                    int z = -q - r;
                    if (Math.abs(z) > radius) {
                        continue;
                    }
                    tmp.add(new de.uniks.stp25.settletp.model.Tile(q, 0, z, null, 0));
                }
            }
            tileCollection = tmp;
        }

        for (de.uniks.stp25.settletp.model.Tile t : tileCollection) {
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

        double offsetX = (pane.getWidth() - boardPixelWidth) / 2 - minX + hexWidth / 2;
        double offsetY = (pane.getHeight() - boardPixelHeight) / 2 - minY + hexSize;

        // Calculate specific vertex position
        de.uniks.stp25.settletp.util.HexGridUtil.Axial axial =
            new de.uniks.stp25.settletp.util.HexGridUtil.Axial(building.x(), building.z());
        javafx.geometry.Point2D tileCenter = de.uniks.stp25.settletp.util.HexGridUtil.axialToPixel(
            axial, hexSize);
        int cornerIdx = de.uniks.stp25.settletp.util.HexGridUtil.apiSideToCornerIndex(
            building.side());
        javafx.geometry.Point2D cp = de.uniks.stp25.settletp.util.HexGridUtil.getHexCorners(
            tileCenter, hexSize)[cornerIdx % 6];

        // Place the component such that its internal origin (0,0) – which we use as logical
        // centre for both hitbox and building graphic – matches the pixel position of the board
        // vertex.  No additional offset is necessary because all child visuals are already
        // centred around (0,0) via their individual translations (see render()).
        setLayoutX(cp.getX() + offsetX);
        setLayoutY(cp.getY() + offsetY);
    }
}
