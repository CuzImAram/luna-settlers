package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import java.util.List;
import java.util.Objects;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class RobberService {

    public static final AppLogger log = AppLogger.of(RobberService.class);

    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public ActiveGameService activeGameService;
    @Inject
    public BoardGeometryService geometryService;

    private Pane boardPane;
    private boolean placeRobber;
    private int robberPosX, robberPosY, robberPosZ;
    private ImageView robberView;

    @Inject
    public RobberService() {
    }

    public void init_Robber(Pane boardPane) {
        this.boardPane = boardPane;

        robberView = new ImageView();
        robberView.setImage(new Image(
            Objects.requireNonNull(
                    getClass().getResource("/de/uniks/stp25/settletp/assets/map/robber/robber.png"))
                .toExternalForm(),  // URL
            0, 0,            // width/height 0 -> original size
            true,            // preserveRatio
            true             // smooth
        ));
        robberView.setScaleX(0.1);
        robberView.setScaleY(0.1);

        // add robber
        boardPane.getChildren().add(robberView);

        // subscribe to the robbers position and render him
        activeGameService.addDispatcher(this);

        // manually draw initial robber position
        this.handleRobEvents();
    }

    /**
     * Handle mouse click events for calculating the clicking of tiles
     *
     * @param e MouseEvent
     */
    public void onBoardClick(MouseEvent e) {

        // get coordinates from mouse click
        double localX = e.getX();
        double localY = e.getY();
        log.debug("RS", "Click received on position :" + localX + "," + localY);

        // remove centering
        double boardX = localX - boardPane.getWidth() / 2.0;
        double boardY = localY - boardPane.getHeight() / 2.0;

        // calc tile from pixel with help of axial coordinates
        double hexSize = geometryService.hexSizeProperty().get();
        HexGridUtil.Axial axial = HexGridUtil.pixelToAxial(
            new javafx.geometry.Point2D(boardX, boardY), hexSize);

        Tile clicked = activeGameCache.getTiles().stream()
            .filter(t -> t.x() == axial.q() && t.z() == axial.r())
            .findFirst()
            .orElse(null);

        if (clicked != null) {
            log.debug("RS", "Hex hit: ({},{},{})  type={} number={}",
                clicked.x(), clicked.y(), clicked.z(), clicked.type(), clicked.numberToken());
            // place robber if allowed
            this.updateRobberPos(clicked);
        }
    }

    /**
     * handle incoming events from the robber
     */
    @OnEvent("rob")
    private void handleRobEvents() {

        this.placeRobber = true;

        log.debug("BS", "Try to place robber");
        Point3D rob = activeGameCache.getLastRob();

        if (rob != null) {
            log.debug("BS", "Robber moved to position: " + rob.x() + " " + rob.y() + " " + rob.z());

            this.robberPosX = rob.x();
            this.robberPosY = rob.y();
            this.robberPosZ = rob.z();

            drawRobber();
        }
    }

    /**
     * updates the robber position if the player is currently allowed or forced
     *
     * @param tile the position where the player shall be placed
     */
    private void updateRobberPos(Tile tile) {

        // only do if a replacement of robber is requested
        if (this.placeRobber) {

            if (tile.x() == this.robberPosX && tile.y() == this.robberPosY
                && tile.z() == this.robberPosZ) {
                log.info("BS", "Robber was placed on previous position!");
                return; // return and keep placeRobber flag to true so user can choose another tile
            }

            // get list of possible targets
            List<Player> players = HexGridUtil.adjacentOwners(tile, activeGameCache);

            if (players == null || players.isEmpty()) {
                log.info("BS",
                    "Tile for new Robber position had no neighbouring player! Place anyway.");
                activeGameService.robPlayer(null,
                    tile.x(), tile.y(), tile.z());
                this.placeRobber = false;
                return; // return and keep placeRobber flag to true so user can choose another tile
            }

            // remove the own player
            String ownPlayerID = this.activeGameCache.getCurrentPlayerProperty().get().userId();
            players.removeIf(p -> ownPlayerID.equals(p.userId()));

            if (players.isEmpty()) {
                log.info("BS",
                    "Tile for new Robber position had only the user itself as a neighbour! Place anyway.");
                activeGameService.robPlayer(null,
                    tile.x(), tile.y(), tile.z());
                this.placeRobber = false;
                return; // return and keep placeRobber flag to true so user can choose another tile
            }

            if (players.size() == 1) {
                // there is only one other player available, choose them
                log.info("BS", "Rob the only player " + players.getFirst().userId());
                activeGameService.robPlayer(this.activeGameCache.getPlayers().getFirst().userId(),
                    tile.x(), tile.y(), tile.z());
                this.placeRobber = false;
            } else {
                // there are multiple players to choose from

                // currently choose the last one :)
                // TODO: make popup for choosing target
                log.info("BS", "There are multiple players to rob from: " + players);
                activeGameService.robPlayer(this.activeGameCache.getPlayers().getLast().userId(),
                    tile.x(), tile.y(), tile.z());

                this.placeRobber = false;
            }
        }
    }

    /**
     * redraw the position of the robber this function will completely re-render the map
     */
    public void drawRobber() {
        this.robberView.setVisible(true);
        double halfW = robberView.getBoundsInLocal().getWidth() / 2.0;
        double halfH = robberView.getBoundsInLocal().getHeight() / 2.0;
        robberView.setLayoutX(this.robberPosX - halfW);
        robberView.setLayoutY(this.robberPosY - halfH);
    }

    public void clean() {
        activeGameService.removeDispatcher(this);
    }

}
