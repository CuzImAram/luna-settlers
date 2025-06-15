package de.uniks.stp25.settletp.controller.ingame;

import de.uniks.stp25.settletp.controller.ingame.components.BuildingComponent;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.BuildingType;
import de.uniks.stp25.settletp.util.HexGridUtil;
import de.uniks.stp25.settletp.util.HexGridUtil.Axial;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Provider;
import javafx.geometry.Point2D;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

/**
 * Helper that renders already placed settlements and cities as well as maintains the
 * vertexNodes-cache used by {@link BoardRendererOptimized}.
 */
public final class BuildingRenderer {

    private BuildingRenderer() {
    }

    /**
     * Renders all Building vertices (settlements / cities) and updates the passed vertex cache.
     *
     * @param boardPane        Target pane
     * @param buildings        List of game buildings
     * @param ownerColors      Player->Color map
     * @param buildingProvider Provider for new BuildingComponent instances
     * @param vertexNodes      Cache mapping vertexKey → component
     * @param usedVertexKeys   Set that is filled with all keys present after rendering (for cleanup)
     * @param hexSize          Hex size in pixels
     * @param offsetX          Global board X offset
     * @param offsetY          Global board Y offset
     * @param hexSizeChanged   True if hexSize differs from previous render
     */
    public static void renderBuildings(
        Pane boardPane,
        List<Building> buildings,
        Map<String, Color> ownerColors,
        Provider<BuildingComponent> buildingProvider,
        Map<String, BuildingComponent> vertexNodes,
        Set<String> usedVertexKeys,
        double hexSize,
        double offsetX,
        double offsetY,
        boolean hexSizeChanged
    ) {
        double buildingBase = hexSize * 0.28;

        if (buildings == null) {
            return;
        }

        for (Building b : buildings) {
            if (b.type() == BuildingEnum.ROAD) {
                continue; // only vertices here
            }
            String key = vertexKey(b);
            usedVertexKeys.add(key);

            BuildingComponent bc = vertexNodes.get(key);
            boolean created = false;
            if (bc == null) {
                bc = buildingProvider.get();
                boardPane.getChildren().add(bc);
                vertexNodes.put(key, bc);
                created = true;
            }

            BuildingType desired = (b.type() == BuildingEnum.CITY) ? BuildingType.CITY
                : BuildingType.SETTLEMENT;

            boolean typeMismatch = bc.getBuildingType() != desired;
            if (created || hexSizeChanged || typeMismatch) {
                Color col = ownerColors.getOrDefault(b.owner(), Color.GREY);
                bc.configureAsBuilding(desired, buildingBase, col);
                bc.toFront();
                bc.setUserData(new int[]{b.x(), b.y(), b.z(), b.side()});
            }

            Point2D pos = buildingCornerPos(b, hexSize, offsetX, offsetY);
            bc.setLayoutX(pos.getX());
            bc.setLayoutY(pos.getY());

            // Dev-Mode label
            if (de.uniks.stp25.settletp.Constants.DEV_MODE) {
                javafx.scene.text.Text lbl = new javafx.scene.text.Text(
                    String.format("(%d,%d,%d) s%d", b.x(), b.y(), b.z(), b.side()));
                lbl.getProperties().put("devLabel", Boolean.TRUE);
                lbl.setMouseTransparent(true);
                lbl.setStyle("-fx-font-size: 8px; -fx-fill: cyan;");
                lbl.applyCss();
                double lw = lbl.getLayoutBounds().getWidth();
                lbl.setLayoutX(pos.getX() - lw / 2);
                lbl.setLayoutY(pos.getY() - hexSize * 0.15);
                boardPane.getChildren().add(lbl);
            }
        }
    }

    private static String vertexKey(Building b) {
        return vertexKey(b.x(), b.y(), b.z(), b.side());
    }

    private static String vertexKey(int x, int y, int z, int side) {
        return "v_" + x + "_" + y + "_" + z + "_" + side;
    }

    /** Returns pixel position of a building corner. */
    private static Point2D buildingCornerPos(Building b, double hexSize, double offsetX,
        double offsetY) {
        Axial axial = new Axial(b.x(), b.z());
        Point2D tileCenter = HexGridUtil.axialToPixel(axial, hexSize);
        Point2D[] corners = HexGridUtil.getHexCorners(tileCenter, hexSize);
        int cornerIdx = HexGridUtil.apiSideToCornerIndex(b.side());
        Point2D c = corners[cornerIdx % 6];
        return new Point2D(c.getX() + offsetX, c.getY() + offsetY);
    }
}
