package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import org.fulib.fx.annotation.param.Param;

/**
 * Road rendered as a line with adjustable length and orientation. A thick stroke visualizes road
 * and simultaneously acts as hitbox (color overlay).
 */
@org.fulib.fx.annotation.controller.Component
public class RoadComponent extends BoardElementComponent {

    public static final AppLogger log = AppLogger.of(RoadComponent.class);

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
    private javafx.event.EventHandler<javafx.scene.input.MouseEvent> interactHandler;

    /* -------------------------------- DEV label support ------------------------------- */
    private javafx.scene.control.Label devLabel;
    private String devText;

    /**
     * Override text for the developer coordinate label attached to this road. If {@code null} the
     * label will automatically be derived from the associated {@link #building} reference (if
     * present).
     */
    public void setDevText(String text) {
        this.devText = text;
        // Show coordinate label only for visible roads, not for plain hitboxes / previews
        if (de.uniks.stp25.settletp.Constants.DEV_MODE && showRoad) {
            render();
        }
    }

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
        javafx.scene.transform.Rotate rot = new javafx.scene.transform.Rotate(orientationDeg, 0, 0);
        hitboxLine.getTransforms().add(rot);
        // Need separate instance for second line
        javafx.scene.transform.Rotate rot2 = new javafx.scene.transform.Rotate(orientationDeg, 0,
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

        /* -------------------------- DEV coordinate label ------------------------------ */
        if (de.uniks.stp25.settletp.Constants.DEV_MODE) {
            String txt = devText;
            if (txt == null) {
                if (building != null) {
                    txt = String.format("R(%d,%d) s%d", building.x(), building.z(), building.side());
                } else {
                    // Attempt to derive from userData (int[]{x,y,z,side}) set on hitboxes
                    Object ud = getUserData();
                    if (ud instanceof int[] data && data.length >= 4) {
                        txt = String.format("R(%d,%d) s%d", data[0], data[2], data[3]);
                    }
                }
            }

            if (txt != null) {
                if (devLabel == null) {
                    devLabel = new javafx.scene.control.Label();
                    devLabel.setMouseTransparent(true);
                    devLabel.setManaged(false);
                    devLabel.setStyle(
                        "-fx-font-size: 12px; -fx-text-fill: yellow; -fx-background-color: rgba(0,0,0,0.7); -fx-padding: 0 2 0 2;");
                    getChildren().add(devLabel);
                }
                devLabel.setText(txt);
                devLabel.applyCss();
                double lw = devLabel.getWidth();
                double lh = devLabel.getHeight();
                // Place at component origin (midpoint of road)
                devLabel.setTranslateX(-lw / 2);
                devLabel.setTranslateY(-lh / 2);
                devLabel.toFront();
            } else if (devLabel != null) {
                getChildren().remove(devLabel);
                devLabel = null;
            }
        } else if (devLabel != null) {
            getChildren().remove(devLabel);
            devLabel = null;
        }
    }
}
