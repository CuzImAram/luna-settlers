package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.util.AppLogger;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;

/**
 * Road rendered as a line with adjustable length and orientation. A thick stroke visualizes road
 * and simultaneously acts as hitbox (color overlay).
 */
@org.fulib.fx.annotation.controller.Component
public class RoadComponent extends BoardElementComponent {

    private double length = 30;
    private double width = 6;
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

    /**
     * Interaction handler for hitbox clicks
     */
    private javafx.event.EventHandler<javafx.scene.input.MouseEvent> interactHandler;

    @javax.inject.Inject
    public RoadComponent() {
        // Add both lines, road first so hitbox on top
        getChildren().addAll(roadLine, hitboxLine);
        // keep local coordinates exact
        hitboxLine.setManaged(false);
        roadLine.setManaged(false);

        // Only painted lines should capture clicks, not bounding box
        setPickOnBounds(false);
    }

    public void setLength(double len) {
        this.length = len;
    }

    public void setWidth(double w) {
        this.width = w;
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

    /* ------------------------------------------------ preview API ---------------------- */

    /**
     * Enables a hover preview that temporarily shows the road in the given color when the mouse
     * pointer moves over the hitbox. Only has an effect if this component is currently configured
     * as a hitbox (i.e., the road is not already placed).
     */
    public void enablePreview(Color color) {
        logger.info("Preview", "Preview enabled for road hitbox");
        this.previewEnabled = true;
        this.previewColor = color != null ? color : Color.DARKGRAY;
        attachPreviewHandlers();
    }

    public void disablePreview() {
        this.previewEnabled = false;
        detachPreviewHandlers();
        // ensure road line hidden if it was only preview
        if (!showRoad) {
            roadLine.setStroke(Color.TRANSPARENT);
        }
    }

    private void attachPreviewHandlers() {
        // attach only once
        if (hitboxLine.getOnMouseEntered() == null) {
            logger.info("Preview", "Attaching hover handlers for preview");
            hitboxLine.setOnMouseEntered(e -> {
                if (previewEnabled && !showRoad) {
                    logger.info("Preview", "Hover enter – show preview");
                    roadLine.setStroke(previewColor);
                    roadLine.setStrokeWidth(width);
                    roadLine.setOpacity(0.7);
                }
            });
            hitboxLine.setOnMouseExited(e -> {
                if (previewEnabled && !showRoad) {
                    logger.info("Preview", "Hover exit – hide preview");
                    roadLine.setStroke(Color.TRANSPARENT);
                }
            });
        }
    }

    private void detachPreviewHandlers() {
        hitboxLine.setOnMouseEntered(null);
        hitboxLine.setOnMouseExited(null);
    }

    /* ------------------------------------------------ convenience API ------------------- */

    /**
     * Configure this component to act as an edge hitbox (no road visible).
     */
    public void configureAsHitbox(double length, double width, double orientationDeg,
        boolean showOutline) {
        setLength(length);
        setWidth(width);
        setOrientationDeg(orientationDeg);
        setShowRoad(false);
        setShowHitbox(showOutline);
        render();
    }

    /**
     * Configure this component as a visible road.
     */
    public void configureAsRoad(double length,
        double width,
        double orientationDeg,
        Color playerColor) {
        setLength(length);
        setWidth(width);
        setOrientationDeg(orientationDeg);
        this.roadColor = (playerColor != null) ? playerColor : Color.SIENNA;
        setShowRoad(true);
        setShowHitbox(false);
        render();
    }

    /**
     * Convenience overload preserving previous behaviour (falls back to default color).
     */
    public void configureAsRoad(double length, double width, double orientationDeg) {
        configureAsRoad(length, width, orientationDeg, null);
    }

    /**
     * Register an EventHandler invoked on user interaction with the road hitbox.
     */
    public void setInteractHandler(
        javafx.event.EventHandler<javafx.scene.input.MouseEvent> handler) {
        this.interactHandler = handler;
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
        hitboxLine.setStrokeWidth(width + 2);
        if (showHitbox) {
            hitboxLine.setStroke(Color.WHITE);
            hitboxLine.setOpacity(1.0); // visible solid white bar for debugging
        } else {
            hitboxLine.setStroke(Color.TRANSPARENT);
        }

        /* ---------------------------- style road -------------------------------------- */
        if (showRoad) {
            roadLine.setStroke(roadColor);
            roadLine.setStrokeWidth(width);
            roadLine.setOpacity(1.0);
        } else {
            roadLine.setStroke(Color.TRANSPARENT);
        }

        // Rotate both lines around midpoint
        hitboxLine.getTransforms().clear();
        roadLine.getTransforms().clear();
        javafx.scene.transform.Rotate rot = new javafx.scene.transform.Rotate(orientationDeg, 0, 0);
        hitboxLine.getTransforms().add(rot);
        // Need separate instance for second line
        javafx.scene.transform.Rotate rot2 = new javafx.scene.transform.Rotate(orientationDeg, 0,
            0);
        roadLine.getTransforms().add(rot2);

        // Minimal footprint – origin at edge midpoint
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
    }
}
