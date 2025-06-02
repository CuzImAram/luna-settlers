package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.TileType;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.text.Font;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.param.Param;

/**
 * Visual representation of a single hexagonal tile on the board.
 */
@Component(view = "HexTileComponent.fxml")
public class HexTileComponent extends BoardElementComponent {

    @FXML
    private Polygon hexShape;
    @FXML
    private Label numberLabel;

    @Param("tile")
    public Tile tile;

    /**
     * size of the hex (distance from center to corner)
     */
    private double hexSize = 40;

    @Inject
    public HexTileComponent() {
        // handled by DI
    }

    public void setTile(Tile tile) {
        this.tile = tile;
    }

    public void setHexSize(double size) {
        this.hexSize = size;
    }

    /**
     * Render visual state – polygon points, color and number token.
     */
    @Override
    public void render() {
        if (tile == null) {
            return;
        }

        // Ensure visuals exist
        if (hexShape == null) {
            hexShape = new Polygon();
            this.getChildren().add(hexShape);
        }
        if (numberLabel == null) {
            numberLabel = new Label();
            this.getChildren().add(numberLabel);
        }

        // Update polygon points to match hex size, centered at (0,0)
        hexShape.getPoints().clear();
        double offset = hexSize;
        for (int i = 0; i < 6; i++) {
            double angleRad = Math.toRadians(60 * i - 30);
            double x = offset + hexSize * Math.cos(angleRad);
            double y = offset + hexSize * Math.sin(angleRad);
            hexShape.getPoints().addAll(x, y);
        }

        // Fill the hexagon with the corresponding themed image instead of a plain color
        // The assets are located in resources under assets/map/tiles and follow the naming
        // convention "tile-<name>.png". We map the six logical tile types to the available
        // images once and reuse the Image objects to avoid reloading them on every render
        // invocation.

        // Fill the hexagon with the corresponding themed image, scaled to the tile dimensions
        // Use the component's full logical size so the placeholder image can be centred properly
        double patternWidth = hexSize * 2;
        double patternHeight = hexSize * 2;
        //TODO remove
        hexShape.setFill(
            TileTextures.forType(tile.type() == null ? TileType.DESERT : tile.type(), patternWidth,
                patternHeight));
        // White border with 5 px width as requested
        hexShape.setStroke(Color.WHITE);
        hexShape.setStrokeWidth(5);

        // Number token label
        if (tile.numberToken() > 0) {
            numberLabel.setText(String.valueOf(tile.numberToken()));
            numberLabel.setVisible(true);
        } else {
            numberLabel.setVisible(false);
        }
        numberLabel.setTextFill(Color.WHITE);
        numberLabel.setFont(Font.font(hexSize * 0.6));

        // ensure component has proper size so StackPane centers children correctly
        this.setPrefWidth(hexSize * 2);
        this.setPrefHeight(hexSize * 2);

        // Center the label inside StackPane
        // StackPane already centers children by default


        // Interaction handling – open dialog with tile information
        this.setOnMouseClicked(evt -> {
            openInfoDialog("Tile",
                "Type: " + tile.type() + "\n" +
                    "Token: " + (tile.numberToken() == 0 ? "None" : tile.numberToken()) + "\n" +
                    "Coords: (" + tile.x() + ", " + tile.y() + ", " + tile.z() + ")");
            evt.consume();
        });
    }
}
