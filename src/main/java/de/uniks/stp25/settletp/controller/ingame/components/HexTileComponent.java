package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.util.HexGridUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.text.Font;
import javax.inject.Inject;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.param.Param;

/**
 * Visual representation of a single hexagonal tile on the board.
 */
@Component(view = "HexTileComponent.fxml")
public class HexTileComponent extends BoardElementComponent {

    /**
     * Relative width of the hexagon border (stroke) in relation to the hex size. A value of
     * {@code 0.1} means the stroke is 10 % of the distance from the centre to a corner. The visual
     * width therefore scales with the overall tile size so adjacent hexagons always touch each
     * other without leaving visible gaps, regardless of how small the board is rendered.
     */
    // Thinner borders: reduce relative stroke width from 10 % to 6 % of the hex radius.
    public static final double BORDER_FRACTION = 0.06;

    /**
     * Convenience helper that converts the current hex size to a suitable stroke width.
     */
    public static double strokeWidth(double hexSize) {
        double w = hexSize * BORDER_FRACTION;
        // minimal visible width slightly reduced as well so small boards look less heavy
        if (w < 0.4) {
            return 0.4;
        }
        return w;
    }

    @FXML
    private Polygon hexShape;
    @FXML
    private Label numberLabel;

    // Injected tile reference (used when component created via code-listener)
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
        javafx.geometry.Point2D center = new javafx.geometry.Point2D(hexSize, hexSize);
        javafx.geometry.Point2D[] corners = HexGridUtil.getHexCorners(center, hexSize);
        for (javafx.geometry.Point2D p : corners) {
            hexShape.getPoints().addAll(p.getX(), p.getY());
        }

        // Fill the hexagon with the corresponding themed image instead of a plain color.
        // Assets are located under assets/map/tiles and each TileType enum constant maps to its specific image.

        // Fill the hexagon with the corresponding themed image, scaled to the tile dimensions.
        // Use the component's full logical size so the texture can be centred and cropped appropriately.
        double patternWidth = hexSize * 2;
        double patternHeight = hexSize * 2;
        hexShape.setFill(TileTextures.forType(tile.type(), patternWidth, patternHeight));
        // Border: grey for fields, white otherwise – width scales with hex size
        hexShape.setStroke(Color.GRAY);
        hexShape.setStrokeWidth(strokeWidth(hexSize));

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
        // Keine eigene Klick-Interaktion mehr
    }
}
