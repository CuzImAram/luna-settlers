package de.uniks.stp25.settletp.controller.ingame.components;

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
    private final Line hitboxLine = new Line();

    /* --- visualisation flags -------------------------------------------------------------- */
    private boolean showHitbox = true;
    private boolean showRoad = false;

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
            hitboxLine.setOpacity(0.8);
        } else {
            hitboxLine.setStroke(Color.TRANSPARENT);
        }

        /* ---------------------------- style road -------------------------------------- */
        if (showRoad) {
            roadLine.setStroke(Color.SIENNA);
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
        javafx.scene.transform.Rotate rot2 = new javafx.scene.transform.Rotate(orientationDeg, 0, 0);
        roadLine.getTransforms().add(rot2);

        // Minimal footprint – origin at edge midpoint
        setPrefSize(1, 1);

        // Ensure hitbox line stays on top for visible outline
        hitboxLine.toFront();

        hitboxLine.setOnMouseClicked(event -> {
            if (!showRoad) {
                setShowRoad(true);
                render();
            }
            event.consume();
        });
    }
}
