package de.uniks.stp25.settletp.controller.ingame.components;

import javafx.scene.input.MouseEvent;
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

    private final Line line = new Line();

    @javax.inject.Inject
    public RoadComponent() {
        getChildren().add(line);
        // do not let StackPane auto-position the line; keep its local coordinates exact
        line.setManaged(false);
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

    @Override
    public void render() {
        // Define line from -len/2 to +len/2 along local X axis
        line.setStartX(-length / 2);
        line.setStartY(0);
        line.setEndX(length / 2);
        line.setEndY(0);

        // Visual style
        line.setStroke(Color.SIENNA);
        line.setStrokeWidth(width);
        // Hitbox overlay (semi-transparent)
        line.setStroke(Color.rgb(255, 215, 0, 0.6));

        // Rotate the line around its midpoint
        line.getTransforms().clear();
        line.getTransforms().add(new javafx.scene.transform.Rotate(orientationDeg, 0, 0));

        // Minimal footprint – origin at edge midpoint
        setPrefSize(1, 1);

        this.setOnMouseClicked(event -> {
            openInfoDialog("Road",
                "Length: " + length + "\n" +
                    "Orientation: " + orientationDeg + "°");
            event.consume();
        });
    }
}
