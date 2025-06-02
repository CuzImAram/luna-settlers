package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.enums.BuildingType;
import javafx.scene.Node;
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

    /**
     * Radius of the hitbox / settlement in pixels (for city this value is scaled).
     */
    private double baseSize = 8;

    /* --- visualisation flags -------------------------------------------------------------- */

    /**
     * If {@code true} a subtle white outline of the hitbox is rendered so the user knows the
     * component is interactive.
     */
    private boolean showHitbox = true;

    /**
     * If {@code true} the actual building (settlement or city) is drawn; otherwise it's hidden.
     */
    private boolean showBuilding = false;

    private Node hitboxShape;     // circle that is always present (for picking & optional outline)
    private Node buildingShape;   // circle or rectangle – only present if showBuilding == true

    public BuildingComponent() {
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

    public void setShowBuilding(boolean show) {
        this.showBuilding = show;
    }

    @Override
    public void render() {
        getChildren().clear();

        /* ------------------------------------------------ hitbox ------------------------- */
        Circle hitbox = new Circle(baseSize);
        hitbox.setFill(Color.TRANSPARENT);
        if (showHitbox) {
            hitbox.setStroke(Color.WHITE);
            hitbox.setStrokeWidth(1.5);
            hitbox.setStrokeType(StrokeType.INSIDE);
            hitbox.setOpacity(0.8);
        }
        hitbox.setTranslateX(-baseSize);
        hitbox.setTranslateY(-baseSize);
        hitboxShape = hitbox;

        /* ------------------------------------------------ building visuals --------------- */
        if (showBuilding && type != BuildingType.NONE) {
            switch (type) {
                case SETTLEMENT -> {
                    Circle c = new Circle(baseSize);
                    c.setFill(Color.SADDLEBROWN);
                    c.setTranslateX(-c.getRadius());
                    c.setTranslateY(-c.getRadius());
                    buildingShape = c;
                }
                case CITY -> {
                    double size = baseSize * 1.8;
                    Rectangle r = new Rectangle(size, size);
                    r.setArcWidth(size * 0.2);
                    r.setArcHeight(size * 0.2);
                    r.setFill(Color.GRAY);
                    r.setTranslateX(-size / 2);
                    r.setTranslateY(-size / 2);
                    buildingShape = r;
                }
                default -> buildingShape = null;
            }
            if (buildingShape != null) {
                getChildren().add(buildingShape);
            }
        }

        // Add hitbox last so outline is visible on top of any building graphic
        getChildren().add(hitboxShape);

        // Pref size for layout centre – always at least the hitbox size so it captures events
        setPrefSize(baseSize * 2, baseSize * 2);

        // attach click handler to hitbox shape directly so only its area is clickable
        hitbox.setOnMouseClicked(event -> {
            if (type == BuildingType.NONE) {
                setBuildingType(BuildingType.SETTLEMENT);
                setShowBuilding(true);
                render();
            }
            event.consume();
        });
    }
}
