package de.uniks.stp25.settletp.util;

import static java.lang.Math.*;

import de.uniks.stp25.settletp.controller.ingame.components.*;
import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.services.*;
import javafx.geometry.*;
import javafx.scene.layout.*;
import javafx.scene.shape.*;
import javax.inject.*;

@Singleton
public class BoardRendererService {

    @Inject
    public ActiveGameCache activeGameCache;

    @Inject
    public ActiveGameService activeGameService;

    @Inject
    public BoardRendererService() {

    }

    private Pane boardPane;

    private int hexSize = 80;

    public void init(Pane boardPane, Game game) {

        //TODO: move to inGameController
        if (game == null || !game.started()) {
            return;
        }
        activeGameCache.setGameIDandInit(game._id());

        this.boardPane = boardPane;
    }

    public void populateTiles() {
        boardPane.getChildren().clear();
        activeGameCache.getTiles().forEach(t -> {
            Point2D coords = toCartesian(t);
            Polygon hex = createHexagon(coords.getX()*hexSize, coords.getY()*hexSize, hexSize);
            hex.setFill(TileTextures.forType(t.type(), hex.getBoundsInLocal().getWidth(), hex.getBoundsInLocal().getHeight()));
            boardPane.getChildren().add(hex);
        });
        System.out.println(activeGameCache.getTiles().size());
    }

    private Point2D toCartesian(Tile tile) {
        double x = sqrt(3) * (-tile.y() - (double) tile.z()/2);
        double y = 1.5f * tile.z();
        return new Point2D(x, y);
    }

    private Polygon createHexagon(double centerX, double centerY, double size) {
        Polygon hex = new Polygon();
        for (int i = 0; i < 6; i++) {
            double angle = Math.toRadians(60 * i - 30); // Hexagon points offset by -30 degrees
            double px = centerX + size * Math.cos(angle);
            double py = centerY + size * Math.sin(angle);
            hex.getPoints().addAll(px, py);
        }
        return hex;
    }

}
