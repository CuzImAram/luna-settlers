package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.enums.BuildingType;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.StrokeType;
import javax.inject.Inject;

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
    private boolean showHitbox = false;

    /**
     * If {@code true} the actual building (settlement or city) is drawn; otherwise it's hidden.
     */
    private boolean showBuilding = false;

    private Node hitboxShape;     // circle that is always present (for picking & optional outline)
    private Node buildingShape;   // circle or rectangle – only present if showBuilding == true

    /**
     * Interaction handler supplied by API user
     */
    private javafx.event.EventHandler<javafx.scene.input.MouseEvent> interactHandler;

    @Inject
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

    /**
     * Register an EventHandler that will be invoked when the user clicks the hitbox. Replaces any
     * previous handler.
     */
    public void setInteractHandler(
        javafx.event.EventHandler<javafx.scene.input.MouseEvent> handler) {
        this.interactHandler = handler;
    }

    public void setShowBuilding(boolean show) {
        this.showBuilding = show;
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
    public void configureAsBuilding(BuildingType type, double baseSize) {
        setBuildingType(type);
        setBaseSize(baseSize);
        setShowBuilding(true);
        setShowHitbox(false);
        render();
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
            hitbox.setStrokeWidth(1.5);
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
            javafx.scene.image.Image img = FigureTextures.forType(type);
            if (img != null) {
                double sizeFactor = (type == BuildingType.CITY) ? 1.8 : 1.3;
                double size = baseSize * sizeFactor * 2; // baseSize is radius
                javafx.scene.image.ImageView iv = new javafx.scene.image.ImageView(img);
                iv.setPreserveRatio(true);
                iv.setFitWidth(size);
                iv.setFitHeight(size);
                iv.setTranslateX(-size / 2);
                iv.setTranslateY(-size / 2);
                iv.setMouseTransparent(true);
                iv.setManaged(false);
                buildingShape = iv;
            } else {
                buildingShape = null;
            }
            if (buildingShape != null) {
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
    }
}
