package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.util.HexGridUtil.BORDER_WIDTH_PX;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexGridUtil;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.event.EventHandler;
import javafx.geometry.Point2D;
import javafx.scene.Parent;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.transform.Rotate;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.param.Param;

/**
 * Road rendered as a line with adjustable length and orientation. A thick stroke visualizes road
 * and simultaneously acts as hitbox (color overlay).
 */
@Component
public class RoadComponent extends BoardElementComponent {

    public static final AppLogger log = AppLogger.of(RoadComponent.class);

    /**
     * Same rationale as in {@link BuildingComponent}: layout is now fully controlled by
     * InGameController so any internal auto-repositioning must be disabled to prevent
     * inconsistencies between preview and final placement.
     */
    private static final boolean EXTERNAL_POSITIONING = true;

    private double length = 30;
    /**
     * Thickness (stroke width) of the road line.  Named differently than the JavaFX layout width
     * property to avoid accidental overwrites triggered by the layout system (which previously led
     * to gigantic preview strokes).
     */
    private double thickness = 6;
    private double orientationDeg = 0;

    private final Line roadLine = new Line();

    /**
     * Stroke color used for visible roads. Defaults to the previous hard-coded {@link Color#SIENNA}
     * but can be adjusted per instance so that roads can be rendered in the owning player's color.
     */
    private Color roadColor = Color.SIENNA;

    private boolean previewEnabled = false;
    private Color previewColor = Color.DARKGRAY;

    private static final AppLogger logger = AppLogger.of(RoadComponent.class);
    private final Line hitboxLine = new Line();

    /* --- visualisation flags -------------------------------------------------------------- */
    private boolean showHitbox = false;
    private boolean showRoad = false;

    // Model reference for fxFor binding (not yet in active use)
    @Param("building")
    public Building building;

    /**
     * Interaction handler for hitbox clicks
     */
    private EventHandler<MouseEvent> interactHandler;

    /* ------------------------------------------------ geometry helpers ------------------- */

    @Inject
    BoardGeometryService geometryService;

    @Inject
    ActiveGameCache activeGameCache;

    private final ChangeListener<Number> sizeListener = (obs, o, n) -> updatePosition();

    private boolean listenersAttached = false;

    @javax.inject.Inject
    public RoadComponent() {
        log.info("Render", "Creating new RoadComponent at {}", building);
        // Add both lines, road first so hitbox on top
        getChildren().addAll(roadLine, hitboxLine);
        // keep local coordinates exact
        hitboxLine.setManaged(false);
        hitboxLine.setPickOnBounds(true);
        roadLine.setManaged(false);

        // Allow StackPane itself to capture hover events across its bounding box so preview works
        // reliably. Clicks remain bound to the hitboxLine only.
        setPickOnBounds(true);
    }

    public void setLength(double len) {
        this.length = len;
    }

    public void setStrokeThickness(double t) {
        this.thickness = t;
    }

    public void setOrientationDeg(double deg) {
        this.orientationDeg = deg;
    }

    public void setShowHitbox(boolean show) {
        this.showHitbox = show;
    }

    public void setShowRoad(boolean show) {
        this.showRoad = show;
    }

    public boolean isRoadVisible() {
        return showRoad;
    }

    /* ------------------------------------------------ unified state API  (for refactored controller) ---------------------- */

    /**
     * Shows this component as an empty, interactive hitbox (no visible road). Convenience wrapper
     * around {@link #configureAsHitbox(double, double, double, boolean)} preserving the current
     * cached geometry values.
     */
    public void showEmptyHitbox() {
        configureAsHitbox(length, thickness, orientationDeg, false);
    }

    /**
     * Enables a coloured preview of the still un-built road while the mouse hovers over the
     * hitbox.
     *
     * @param color Colour that should be displayed during preview.
     */
    public void showPreview(Color color) {
        showEmptyHitbox(); // ensure hitbox state applied first
        enablePreview(color);
    }

    /**
     * Switch component into its final, built state.
     *
     * @param color Owner/player colour of the road.
     */
    public void showBuilt(Color color) {
        configureAsRoad(length, thickness, orientationDeg, color);
    }

    /**
     * Removes any mouse interaction from this road.
     */
    public void disableInteraction() {
        setInteractHandler(null);
        setMouseTransparent(true);
    }

    /**
     * Enables mouse interaction using the supplied handler and makes the hitbox receptive for
     * events.
     */
    public void enableInteraction(EventHandler<MouseEvent> handler) {
        setInteractHandler(handler);
        setMouseTransparent(false);
    }

    /**
     * Returns {@code true} if no road has been placed on this component yet (i.e. it is only a
     * hitbox placeholder).
     */
    public boolean isEmpty() {
        return !showRoad;
    }

    /**
     * Returns {@code true} if this component is currently displaying a coloured preview.
     */
    public boolean isInPreview() {
        return previewEnabled;
    }

    /**
     * Convenience alias used by InGameController during visual updates.
     */
    public boolean isBuilt() {
        return showRoad;
    }

    /* ------------------------------------------------ preview API ---------------------- */

    /**
     * Enables a hover preview that temporarily shows the road in the given color when the mouse
     * pointer moves over the hitbox. Only has an effect if this component is currently configured
     * as a hitbox (i.e., the road is not already placed).
     */
    public void enablePreview(Color color) {
        logger.debug("Preview", "enablePreview color {}", color);
        this.previewEnabled = true;
        this.previewColor = color != null ? color : Color.DARKGRAY;
        attachPreviewHandlers();
        Platform.runLater(this::toFront);
        setMouseTransparent(false);
    }

    public void disablePreview() {
        logger.debug("Preview", "disablePreview on component {}", this);
        this.previewEnabled = false;
        detachPreviewHandlers();
        // ensure road line hidden if it was only preview
        if (!showRoad) {
            roadLine.setStroke(Color.TRANSPARENT);
        }
        setMouseTransparent(true);
    }

    private void attachPreviewHandlers() {
        // attach only once
        if (getOnMouseEntered() == null) {
            //logger.debug("Preview", "Attaching hover handlers for preview (component-wide)");

            setOnMouseEntered(e -> {
                if (previewEnabled && !showRoad) {
                    roadLine.setStroke(previewColor);
                    roadLine.setStrokeWidth(thickness);
                    roadLine.setOpacity(1.0);
                }
            });

            setOnMouseExited(e -> {
                if (previewEnabled && !showRoad) {
                    roadLine.setStroke(Color.TRANSPARENT);
                }
            });
        }
    }

    private void detachPreviewHandlers() {
        hitboxLine.setOnMouseEntered(null);
        hitboxLine.setOnMouseExited(null);
    }

    /* --------------------------------------------------- public cleanup API ------------------- */

    /**
     * Releases all listeners and event handlers so this component can be garbage-collected after
     * leaving a game. Should be invoked by the owning controller during teardown.
     */
    public void destroy() {
        // Detach preview hovers
        detachPreviewHandlers();

        // Remove dynamic size listeners
        if (geometryService != null) {
            geometryService.hexSizeProperty().removeListener(sizeListener);
        }

        if (getParent() instanceof javafx.scene.layout.Pane pane) {
            pane.widthProperty().removeListener(sizeListener);
            pane.heightProperty().removeListener(sizeListener);
        }
    }

    /* ------------------------------------------------ convenience API ------------------- */

    /**
     * Configure this component to act as an edge hitbox (no road visible).
     */
    public void configureAsHitbox(double length, double strokeWidth, double orientationDeg,
        boolean showOutline) {

        logger.debug("Config", "configureAsHitbox len {} stroke {} orient {} outline {}", length,
            strokeWidth, orientationDeg, showOutline);
        setLength(length);
        setStrokeThickness(strokeWidth);
        setOrientationDeg(orientationDeg);
        setShowRoad(false);
        setShowHitbox(showOutline);
        render();
    }

    /**
     * Configure this component as a visible road.
     */
    public void configureAsRoad(double length,
        double strokeWidth,
        double orientationDeg,
        Color playerColor) {
        logger.debug("Config", "configureAsRoad len {} stroke {} orient {} color {}", length,
            strokeWidth, orientationDeg, playerColor);
        setLength(length);
        setStrokeThickness(strokeWidth);
        setOrientationDeg(orientationDeg);
        this.roadColor = (playerColor != null) ? playerColor : Color.SIENNA;
        setShowRoad(true);
        setShowHitbox(false);
        render();
    }

    /**
     * Convenience overload preserving previous behaviour (falls back to default color).
     */
    public void configureAsRoad(double length, double strokeWidth, double orientationDeg) {
        configureAsRoad(length, strokeWidth, orientationDeg, null);
    }

    /**
     * Register an EventHandler invoked on user interaction with the road hitbox.
     */
    public void setInteractHandler(
        javafx.event.EventHandler<javafx.scene.input.MouseEvent> handler) {
        this.interactHandler = handler;
        // Re-render so that the handler is attached to the (potentially new) hitboxLine.
        render();
    }

    @Override
    public void render() {
        // Define line from -len/2 to +len/2 along local X axis

        /* --------------------------- update geometry ---------------------------------- */
        hitboxLine.setStartX(-length / 2);
        hitboxLine.setStartY(0);
        hitboxLine.setEndX(length / 2);
        hitboxLine.setEndY(0);

        roadLine.setStartX(-length / 2);
        roadLine.setStartY(0);
        roadLine.setEndX(length / 2);
        roadLine.setEndY(0);

        /* ---------------------------- style hitbox ------------------------------------ */
        hitboxLine.setStrokeWidth(thickness + 6); // enlarge hitbox area for easier hovering
        if (showHitbox) {
            hitboxLine.setStroke(Color.WHITE);
            hitboxLine.setOpacity(1.0); // visible solid white bar for debugging
        } else {
            hitboxLine.setStroke(Color.TRANSPARENT);
        }

        /* ---------------------------- style road -------------------------------------- */
        if (showRoad) {
            roadLine.setStroke(roadColor);
            roadLine.setStrokeWidth(thickness);
            roadLine.setOpacity(1.0);
        } else {
            roadLine.setStroke(Color.TRANSPARENT);
        }

        // Rotate both lines around midpoint
        hitboxLine.getTransforms().clear();
        roadLine.getTransforms().clear();
        Rotate rot = new Rotate(orientationDeg, 0, 0);
        hitboxLine.getTransforms().add(rot);
        // Need separate instance for second line
        Rotate rot2 = new Rotate(orientationDeg, 0,
            0);
        roadLine.getTransforms().add(rot2);

        // Minimal footprint – origin at edge midpoint
        // Minimal footprint at the road's midpoint keeps positioning exact. For picking we rely on
        // hitboxLine.setPickOnBounds(true) together with an increased stroke width (thickness+6).
        setPrefSize(1, 1);

        // Ensure hitbox line stays on top for visible outline
        hitboxLine.toFront();

        // Delegate click to external handler if provided
        hitboxLine.setOnMouseClicked(event -> {
            if (interactHandler != null) {
                interactHandler.handle(event);
            }
            event.consume();
        });

        // ------------- auto relayout -----------------------------------------------
        updatePosition();
        attachListenersIfNeeded();
    }

    /* ------------------------------------------------ internal relayout logic ------------------ */

    private void attachListenersIfNeeded() {
        if (listenersAttached) {
            return;
        }
        listenersAttached = true;

        if (geometryService != null) {
            geometryService.hexSizeProperty().addListener(sizeListener);
        }

        parentProperty().addListener((obs, oldP, newP) -> {
            if (oldP instanceof Pane op) {
                op.widthProperty().removeListener(sizeListener);
                op.heightProperty().removeListener(sizeListener);
            }
            if (newP instanceof Pane np) {
                np.widthProperty().addListener(sizeListener);
                np.heightProperty().addListener(sizeListener);
                updatePosition();
            }
        });

        if (getParent() instanceof Pane pane) {
            pane.widthProperty().addListener(sizeListener);
            pane.heightProperty().addListener(sizeListener);
        }
    }

    private void updatePosition() {
        if (EXTERNAL_POSITIONING) {
            return;
        }
        if (building == null || geometryService == null) {
            return;
        }

        Parent parentNode = getParent();
        if (!(parentNode instanceof Pane pane)) {
            return;
        }

        double hexSize = geometryService.hexSizeProperty().get();
        if (hexSize <= 0) {
            return;
        }

        // determine board bounding box similar to BuildingComponent
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;

        Collection<Tile> tilesCol = getTiles();

        for (Tile t : tilesCol) {
            Point2D pix = HexGridUtil.axialToPixel(
                new HexGridUtil.Axial(t.x(), t.z()), hexSize);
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

        // Determine edge position for this road
        int edgeIdx = HexGridUtil.deduceEdgeIndex(
            building.side(), building.x(), building.y(), building.z());

        Point2D tileCenter = HexGridUtil.axialToPixel(
            new HexGridUtil.Axial(building.x(), building.z()), hexSize);

        Point2D edgeCenter = HexGridUtil.roadCenter(
            tileCenter, hexSize, edgeIdx, BORDER_WIDTH_PX);

        // No additional offset is necessary – HexGridUtil.roadCenter already returns the exact
        // geometric midpoint of the edge for all six orientations.  Earlier versions shifted the
        // centre for diagonal roads which caused a systematic one-tile misplacement for side 7
        // and 11.  Removing the extra translation realigns those roads with their correct hex
        // edge.

        setLayoutX(edgeCenter.getX() + offsetX);
        setLayoutY(edgeCenter.getY() + offsetY);
    }

    private Collection<Tile> getTiles() {
        Collection<Tile> tilesCol;
        if (activeGameCache != null && activeGameCache.getTiles() != null
            && !activeGameCache.getTiles().isEmpty()) {
            tilesCol = activeGameCache.getTiles();
        } else {
            List<Tile> tmp = new ArrayList<>();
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
            tilesCol = tmp;
        }
        return tilesCol;
    }
}
