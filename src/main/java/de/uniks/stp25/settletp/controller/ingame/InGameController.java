package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.controller.ingame.components.HexTileComponent;
import de.uniks.stp25.settletp.controller.ingame.components.SettlementComponent;
import de.uniks.stp25.settletp.controller.ingame.components.CityComponent;
import de.uniks.stp25.settletp.controller.ingame.components.RoadComponent;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.enums.TileType;
import java.util.ArrayList;
import java.util.List;
import javax.inject.Inject;
import javax.inject.Provider;
import javafx.fxml.FXML;
import javafx.scene.layout.Pane;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnRender;

/**
 * Controller responsible for rendering the game board as a collection of modular components.
 */
@Controller
@Title("SettleTP - In Game")
public class InGameController extends SimpleController {

    private double hexSize = 40;
    private double hexWidth = Math.sqrt(3) * hexSize;

    @FXML
    private Pane boardPane;

    @Inject
    public Provider<HexTileComponent> tileComponentProvider;

    @Inject
    public Provider<SettlementComponent> settlementProvider;

    @Inject
    public Provider<CityComponent> cityProvider;

    @Inject
    public Provider<RoadComponent> roadProvider;

    @Inject
    public InGameController() {
    }

    private boolean resizeListenersAdded = false;

    @OnRender
    public void renderBoard() {
        boardPane.getChildren().clear();

        if (!resizeListenersAdded) {
            resizeListenersAdded = true;
            boardPane.widthProperty().addListener((obs, oldV, newV) -> renderBoard());
            boardPane.heightProperty().addListener((obs, oldV, newV) -> renderBoard());
        }

        List<Tile> tiles = generateStaticTiles();

        // Dynamically determine hex size to fit pane
        int radius = 2;
        int cols = radius * 2 + 1; // 5
        int rows = cols; // 5

        double maxHexSizeByWidth = boardPane.getWidth() / (Math.sqrt(3) * (cols - 0.5));
        double maxHexSizeByHeight = boardPane.getHeight() / (2 + 1.5 * (rows - 1));

        hexSize = Math.min(maxHexSizeByWidth, maxHexSizeByHeight) * 0.9; // leave margin
        if (hexSize < 5) hexSize = 5; // minimal visible size

        hexWidth = Math.sqrt(3) * hexSize;

        class RenderInfo {
            Tile tile;
            double cx;
            double cy;
            RenderInfo(Tile t, double x, double y){tile=t;cx=x;cy=y;}
        }

        List<RenderInfo> renderInfos = new ArrayList<>();

        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = Double.MIN_VALUE, maxY = Double.MIN_VALUE;

        // First pass – compute axial -> pixel center positions, establish bounds
        for (Tile tile : tiles) {
            int q = tile.x();
            int r = tile.z(); // axial r = cube z (for pointy-top layout)

            double cx = hexWidth * (q + r / 2.0);
            double cy = (3.0 / 2.0) * hexSize * r;

            renderInfos.add(new RenderInfo(tile, cx, cy));

            if (cx < minX) minX = cx;
            if (cy < minY) minY = cy;
            if (cx > maxX) maxX = cx;
            if (cy > maxY) maxY = cy;
        }

        double boardPixelWidth = (maxX - minX) + hexWidth;
        double boardPixelHeight = (maxY - minY) + hexSize * 2;

        double offsetX = (boardPane.getWidth() - boardPixelWidth) / 2 - minX + hexWidth / 2;
        double offsetY = (boardPane.getHeight() - boardPixelHeight) / 2 - minY + hexSize;

        // Create tile components
        for (RenderInfo info : renderInfos) {
            HexTileComponent comp = tileComponentProvider.get();
            comp.setTile(info.tile);
            comp.setHexSize(hexSize);
            comp.render();

            comp.setLayoutX(info.cx + offsetX - hexSize);
            comp.setLayoutY(info.cy + offsetY - hexSize);

            boardPane.getChildren().add(comp);
        }

        // ------- Demo: add a few board elements ---------
        // Center coordinates for tile (0,0,0)
        double centralCx = offsetX;
        double centralCy = offsetY;

        // Settlement at vertex index 0 (-30°)
        SettlementComponent settlement = settlementProvider.get();
        settlement.setBaseSize(hexSize * 0.3);
        settlement.render();
        double angleRad0 = Math.toRadians(-30);
        settlement.setLayoutX(centralCx + hexSize * Math.cos(angleRad0));
        settlement.setLayoutY(centralCy + hexSize * Math.sin(angleRad0));
        boardPane.getChildren().add(settlement);

        // City at top vertex (i=2, 90°)
        CityComponent city = cityProvider.get();
        city.setBaseSize(hexSize * 0.35);
        city.render();
        double angleRad2 = Math.toRadians(90);
        city.setLayoutX(centralCx + hexSize * Math.cos(angleRad2));
        city.setLayoutY(centralCy + hexSize * Math.sin(angleRad2));
        boardPane.getChildren().add(city);

        // Roads on all six edges of the central hex for alignment verification
        double[] edgeAngles = {0, 60, 120, 180, 240, 300};
        for (double edgeAngle : edgeAngles) {
            // Vertices surrounding this edge lie at angles edgeAngle±30
            double rad1 = Math.toRadians(edgeAngle - 30);
            double rad2 = Math.toRadians(edgeAngle + 30);

            double vx1 = centralCx + hexSize * Math.cos(rad1);
            double vy1 = centralCy + hexSize * Math.sin(rad1);
            double vx2 = centralCx + hexSize * Math.cos(rad2);
            double vy2 = centralCy + hexSize * Math.sin(rad2);

            double mx = (vx1 + vx2) / 2;
            double my = (vy1 + vy2) / 2;

            double edgeLength = Math.hypot(vx2 - vx1, vy2 - vy1);
            double orientationDeg = Math.toDegrees(Math.atan2(vy2 - vy1, vx2 - vx1));

            RoadComponent rc = roadProvider.get();
            rc.setLength(edgeLength);
            rc.setWidth(hexSize * 0.25);
            rc.setOrientationDeg(orientationDeg);
            rc.render();
            rc.setLayoutX(mx);
            rc.setLayoutY(my);
            boardPane.getChildren().add(rc);
        }
    }

    /**
     * Temporary static board layout (radius 2) for development.
     */
    private List<Tile> generateStaticTiles() {
        int radius = 2;
        TileType[] typesCycle = {
            TileType.FOREST,
            TileType.FIELDS,
            TileType.HILLS,
            TileType.MOUNTAINS,
            TileType.PASTURE,
            TileType.DESERT
        };
        int[] numberTokenCycle = {5, 2, 6, 3, 8, 10, 9, 12, 11, 4, 8, 10, 9, 4, 5, 6, 3, 11, 0};

        List<Tile> list = new ArrayList<>();
        int typeIndex = 0, tokenIndex = 0;
        for (int x = -radius; x <= radius; x++) {
            for (int y = Math.max(-radius, -x - radius);
                 y <= Math.min(radius, -x + radius); y++) {
                int z = -x - y;
                TileType t = typesCycle[typeIndex % typesCycle.length];
                int token = numberTokenCycle[tokenIndex % numberTokenCycle.length];
                typeIndex++; tokenIndex++;
                list.add(new Tile(x, y, z, t, token));
            }
        }
        return list;
    }
}
