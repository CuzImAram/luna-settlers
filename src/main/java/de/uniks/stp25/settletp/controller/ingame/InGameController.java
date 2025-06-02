package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.SimpleController;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.geometry.VPos;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Font;
import javafx.scene.text.TextAlignment;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnRender;

/**
 * Controller for the in-game view displayed after the game starts.
 */
@Controller
@Title("SettleTP - In Game")
public class InGameController extends SimpleController {

    @FXML
    private VBox chatBox;

    @FXML
    private HBox gameBox;

    @FXML
    private Canvas map;

    @FXML
    private HBox toolbarBox;


    @Inject
    public InGameController() {

    }


    @OnRender
    public void renderMap() {
        GraphicsContext gc = this.map.getGraphicsContext2D();

        // Clear previous drawings
        gc.clearRect(0, 0, map.getWidth(), map.getHeight());

        // Generate a temporary static map until the backend delivers real data.
        // The board radius of 2 corresponds to the classic Settlers of Catan layout
        // with 19 hexes.
        java.util.List<de.uniks.stp25.settletp.model.Tile> tiles = generateStaticTiles();

        // Hexagon geometry settings (pointy-topped orientation)
        double hexSize = 40;                       // distance from center to corner
        double hexWidth = Math.sqrt(3) * hexSize;  // width of hexagon

        record RenderTile(de.uniks.stp25.settletp.model.Tile tile, double centerX, double centerY) {}

        java.util.List<RenderTile> renderTiles = new java.util.ArrayList<>();

        double minX = Double.MAX_VALUE, maxX = Double.MIN_VALUE;
        double minY = Double.MAX_VALUE, maxY = Double.MIN_VALUE;

        // First pass: compute pixel positions without offsets to obtain bounding box
        for (de.uniks.stp25.settletp.model.Tile tile : tiles) {
            int q = tile.x();
            int r = tile.z();

            double cx = hexWidth * (q + r / 2.0);
            double cy = (3.0 / 2.0) * hexSize * r;

            renderTiles.add(new RenderTile(tile, cx, cy));

            minX = Math.min(minX, cx);
            maxX = Math.max(maxX, cx);
            minY = Math.min(minY, cy);
            maxY = Math.max(maxY, cy);
        }

        // Compute offset so that the board is centered in the canvas
        double boardPixelWidth = (maxX - minX) + hexWidth;   // add one hex width for margin
        double boardPixelHeight = (maxY - minY) + hexSize * 2; // full hex height margin

        double offsetX = (map.getWidth() - boardPixelWidth) / 2 - minX + hexWidth / 2;
        double offsetY = (map.getHeight() - boardPixelHeight) / 2 - minY + hexSize;

        // Configure text rendering for number tokens
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);
        gc.setFont(Font.font(hexSize * 0.6));

        // Second pass: draw tiles with computed offsets
        for (RenderTile rt : renderTiles) {
            de.uniks.stp25.settletp.model.Tile tile = rt.tile();
            double centerX = rt.centerX + offsetX;
            double centerY = rt.centerY + offsetY;

            double[] xPoints = new double[6];
            double[] yPoints = new double[6];
            for (int i = 0; i < 6; i++) {
                double angleRad = Math.toRadians(60 * i - 30);
                xPoints[i] = centerX + hexSize * Math.cos(angleRad);
                yPoints[i] = centerY + hexSize * Math.sin(angleRad);
            }

            // Set fill color based on tile type
            gc.setFill(switch (tile.type()) {
                case DESERT -> javafx.scene.paint.Color.BURLYWOOD;
                case FIELDS -> javafx.scene.paint.Color.GOLD;
                case HILLS -> javafx.scene.paint.Color.INDIANRED;
                case MOUNTAINS -> javafx.scene.paint.Color.DARKGRAY;
                case FOREST -> javafx.scene.paint.Color.FORESTGREEN;
                case PASTURE -> javafx.scene.paint.Color.LIGHTGREEN;
            });

            gc.fillPolygon(xPoints, yPoints, 6);

            // Outline for better visibility
            gc.setStroke(javafx.scene.paint.Color.BLACK);
            gc.strokePolygon(xPoints, yPoints, 6);

            // Draw number token, skip 0 (desert)
            if (tile.numberToken() > 0) {
                gc.setFill(javafx.scene.paint.Color.BLACK);
                gc.fillText(String.valueOf(tile.numberToken()), centerX, centerY);
            }
        }
    }

    private java.util.List<de.uniks.stp25.settletp.model.Tile> generateStaticTiles() {
        java.util.List<de.uniks.stp25.settletp.model.Tile> tiles = new java.util.ArrayList<>();

        // Hexes in a radius 2 board (cube coordinates where x + y + z = 0)
        int radius = 2;
        de.uniks.stp25.settletp.model.enums.TileType[] typesCycle = {
                de.uniks.stp25.settletp.model.enums.TileType.FOREST,
                de.uniks.stp25.settletp.model.enums.TileType.FIELDS,
                de.uniks.stp25.settletp.model.enums.TileType.HILLS,
                de.uniks.stp25.settletp.model.enums.TileType.MOUNTAINS,
                de.uniks.stp25.settletp.model.enums.TileType.PASTURE,
                de.uniks.stp25.settletp.model.enums.TileType.DESERT
        };
        int typeIndex = 0;
        int[] numberTokenCycle = {5, 2, 6, 3, 8, 10, 9, 12, 11, 4, 8, 10, 9, 4, 5, 6, 3, 11, 0};
        int tokenIndex = 0;
        for (int x = -radius; x <= radius; x++) {
            for (int y = Math.max(-radius, -x - radius); y <= Math.min(radius, -x + radius); y++) {
                int z = -x - y;
                de.uniks.stp25.settletp.model.enums.TileType tileType = typesCycle[typeIndex % typesCycle.length];
                typeIndex++;
                int numberToken = numberTokenCycle[tokenIndex % numberTokenCycle.length];
                tokenIndex++;
                tiles.add(new de.uniks.stp25.settletp.model.Tile(x, y, z, tileType, numberToken));
            }
        }
        return tiles;
    }
}