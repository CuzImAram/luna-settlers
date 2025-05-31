package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.enums.BuildingType;
import javafx.scene.Node;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.StrokeType;

/**
 * General component representing a vertex building: either NONE (placeholder), SETTLEMENT or CITY.
 * Always clickable via visible hitbox. Subclasses can preset the type, or callers set it
 * explicitly.
 */
@org.fulib.fx.annotation.controller.Component
public class BuildingComponent extends BoardElementComponent {

    private BuildingType type = BuildingType.NONE;

    private double baseSize = 8; // used for settlement radius

    private Node shape; // current visual node (circle or rectangle)

    public BuildingComponent() {
    }

    public void setBuildingType(BuildingType t) {
        this.type = t;
    }

    public BuildingType getBuildingType() {
        return type;
    }

    public void setBaseSize(double s) {
        this.baseSize = s;
    }

    @Override
    public void render() {
        // Remove old visuals
        getChildren().clear();

        switch (type) {
            case NONE -> {
                Circle hit = new Circle(baseSize);
                hit.setFill(Color.TRANSPARENT);
                hit.setStroke(Color.RED);
                hit.setStrokeWidth(2);
                hit.setStrokeType(StrokeType.INSIDE);
                hit.setOpacity(0.5);
                shape = hit;
            }
            case SETTLEMENT -> {
                Circle c = new Circle(baseSize);
                c.setFill(Color.SADDLEBROWN);
                c.setStroke(Color.RED);
                c.setStrokeWidth(2);
                c.setStrokeType(StrokeType.INSIDE);
                c.setOpacity(0.8);
                shape = c;
            }
            case CITY -> {
                double size = baseSize * 1.8;
                Rectangle r = new Rectangle(size, size);
                r.setArcWidth(size * 0.2);
                r.setArcHeight(size * 0.2);
                r.setFill(Color.GRAY);
                r.setStroke(Color.BLUE);
                r.setStrokeWidth(2);
                r.setStrokeType(StrokeType.INSIDE);
                r.setOpacity(0.8);
                shape = r;
            }
        }

        getChildren().add(shape);

        // center the shape around origin so component position refers to vertex center
        if (shape instanceof Circle cShape) {
            cShape.setTranslateX(-cShape.getRadius());
            cShape.setTranslateY(-cShape.getRadius());
        } else if (shape instanceof Rectangle rShape) {
            rShape.setTranslateX(-rShape.getWidth() / 2);
            rShape.setTranslateY(-rShape.getHeight() / 2);
        }

        // Pref size for layout centre
        double w, h;
        if (shape instanceof Circle c) {
            w = h = c.getRadius() * 2;
        } else if (shape instanceof Rectangle r) {
            w = r.getWidth();
            h = r.getHeight();
        } else {
            w = h = baseSize * 2;
        }
        setPrefSize(w, h);

        this.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            // Handle click events if needed
            System.out.println("Building clicked at: " + event.getX() + ", " + event.getY());
        });
    }
}
