package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.util.HexTopologyUtil.BORDER_WIDTH_PX;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.BoardOffsetUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil;
import de.uniks.stp25.settletp.util.HexCoordUtil.Axial;
import de.uniks.stp25.settletp.util.HexTopologyUtil;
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

    private static final boolean EXTERNAL_POSITIONING = true;
    private double length = 30;
    private double thickness = 6;
    private double orientationDeg = 0;
    private final Line roadLine = new Line();
    private Color roadColor = Color.SIENNA;
    private boolean previewEnabled = false;
    private Color previewColor = Color.DARKGRAY;
    private final Line hitboxLine = new Line();
    private boolean showHitbox = false;
    private boolean showRoad = false;

    // Model reference for fxFor binding (not yet in active use)
    @Param("building")
    public Building building;

    /**
     * Interaction handler for hitbox clicks
     */
    private EventHandler<MouseEvent> interactHandler;

    @Inject
    BoardGeometryService geometryService;
    @Inject
    ActiveGameCache activeGameCache;

    private final ChangeListener<Number> sizeListener = (obs, o, n) -> updatePosition();

    private boolean listenersAttached = false;

    @javax.inject.Inject
    public RoadComponent() {
        getChildren().addAll(roadLine, hitboxLine);
        hitboxLine.setManaged(false);
        hitboxLine.setPickOnBounds(true);
        roadLine.setManaged(false);
        setPickOnBounds(true);
        setViewOrder(0.0);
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
        this.previewEnabled = true;
        this.previewColor = color != null ? color : Color.DARKGRAY;
        attachPreviewHandlers();
        Platform.runLater(this::toFront);
        setMouseTransparent(false);
    }

    public void disablePreview() {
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
        setLength(length);
        setStrokeThickness(strokeWidth);
        setOrientationDeg(orientationDeg);
        this.roadColor = (playerColor != null) ? playerColor : Color.SIENNA;
        setShowRoad(true);
        setShowHitbox(false);
        render();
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

        if (getOnMouseClicked() == null) {
            setOnMouseClicked(event -> {
                if (interactHandler != null) {
                    interactHandler.handle(event);
                }
                event.consume();
            });
        }

        // ------------- auto relay out -----------------------------------------------
        updatePosition();
        attachListenersIfNeeded();
    }

    /* ------------------------------------------------ internal relay out logic ------------------ */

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
        Point2D offset = BoardOffsetUtil.computeOffsets(getTiles(),
            hexSize,
            pane.getWidth(),
            pane.getHeight());
        double offsetX = offset.getX();
        double offsetY = offset.getY();

        // Determine edge position for this road
        int edgeIdx = HexTopologyUtil.deduceEdgeIndex(
            building.side(), building.x(), building.y(), building.z());

        Point2D tileCenter = HexCoordUtil.axialToPixel(
            new Axial(building.x(), building.z()), hexSize);

        Point2D edgeCenter = HexCoordUtil.roadCenter(
            tileCenter, hexSize, edgeIdx, BORDER_WIDTH_PX);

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
