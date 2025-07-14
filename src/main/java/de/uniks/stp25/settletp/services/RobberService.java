package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.ingame.components.RobberPopupComponent;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.HexGridUtil;
import de.uniks.stp25.settletp.util.HexGridUtil.Axial;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javafx.geometry.Point2D;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.Pane;
import javafx.stage.Popup;
import javax.inject.Inject;
import javax.inject.Provider;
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
    @Inject
    public Provider<RobberPopupComponent> robberPopupComponentProvider;
    @Inject
    Provider<App> appProvider;

    private Pane boardPane;
    private boolean placeRobber = false;
    private int robberPosX, robberPosY, robberPosZ;
    private double offsetX = 0;
    private double offsetY = 0;
    private ImageView robberView;
    private ImageView highlightView;
    private boolean hoverActive;

    // robbing popup
    private final Popup robberPopup = new Popup();

    @Inject
    public RobberService() {
    }

    public void initRobber(Pane boardPane) {
        this.boardPane = boardPane;

        if (boardPane == null) {
            log.info("RS", "Set board pane to null");
            return;
        }

        robberView = new ImageView();
        robberView.setImage(new Image(Objects.requireNonNull(
                getClass().getResource("/de/uniks/stp25/settletp/assets/map/robber/robber.png"))
            .toExternalForm(),  // URL
            0, 0,            // width/height 0 -> original size
            true,            // preserveRatio
            true             // smooth
        ));
        robberView.setScaleX(0.1);
        robberView.setScaleY(0.1);

        highlightView = new ImageView();
        highlightView.setImage(new Image(Objects.requireNonNull(
                getClass().getResource("/de/uniks/stp25/settletp/assets/map/robber/hexHighlight.png"))
            .toExternalForm(),  // URL
            0, 0,            // width/height 0 -> original size
            true,            // preserveRatio
            true             // smooth
        ));
        highlightView.setScaleX(0.14);
        highlightView.setScaleY(0.14);

        // disable robber events at start
        finishRob();

        // add event handler for mouse clicks
        boardPane.addEventHandler(MouseEvent.MOUSE_CLICKED, this::onBoardClick);

        // add robber
        boardPane.getChildren().add(robberView);
        // add highlight
        boardPane.getChildren().add(highlightView);

        // subscribe to the robbers position and render him
        activeGameService.addDispatcher(this);

        // subscribe to position updates
        activeGameCache.setRobberDrawCallback(this::updateRobberPos);

        // manually draw initial robber position
        this.handleRobEvents();
    }

    /**
     * Cleans up ImageViews, popup and event handlers so they can be garbage-collected. May be
     * called multiple times safely.
     */
    public void destroy() {
        if (boardPane != null) {
            boardPane.removeEventHandler(MouseEvent.MOUSE_CLICKED, this::onBoardClick);
            boardPane.removeEventHandler(MouseEvent.MOUSE_MOVED, this::onMouseMove);

            // Remove ImageViews from scene graph
            boardPane.getChildren().remove(robberView);
            boardPane.getChildren().remove(highlightView);
        }

        // Hide and clear popup
        if (robberPopup.isShowing()) {
            robberPopup.hide();
        }
        robberPopup.getContent().clear();

        // Unsubscribe from ActiveGameService event dispatcher
        try {
            activeGameService.removeDispatcher(this);
        } catch (Exception ignored) {
        }

        // Null references to allow GC
        robberView = null;
        highlightView = null;
        boardPane = null;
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
        Axial axial = HexGridUtil.pixelToAxial(
            new javafx.geometry.Point2D(boardX, boardY), hexSize);

        Tile clicked = activeGameCache.getTiles().stream()
            .filter(t -> t.x() == axial.q() && t.z() == axial.r()).findFirst().orElse(null);

        if (clicked != null) {
            log.debug("RS", "Hex hit: ({},{},{})  type={} number={}", clicked.x(), clicked.y(),
                clicked.z(), clicked.type(), clicked.numberToken());
            // place robber if allowed
            this.moveRobberPos(clicked);
        }
    }

    /**
     * handle incoming events from the robber
     */
    @OnEvent("rob")
    private void handleRobEvents() {

        if (activeGameCache != null) {

            log.debug("RS", "Try to place robber");
            Point3D rob = activeGameCache.getLastRob();

            if (rob != null) {
                this.placeRobber = true;
                // add event handler for mouse hover preview
                if (!hoverActive) {
                    this.hoverActive = true;
                    boardPane.addEventHandler(MouseEvent.MOUSE_MOVED, this::onMouseMove);
                }
            } else {
                initRobberToDesert();
                rob = activeGameCache.getLastRob();
            }
            log.debug("RS", "Robber moved to position: " + rob.x() + " " + rob.y() + " " + rob.z());
        }
    }


    private void onMouseMove(MouseEvent mouseEvent) {
        if (!hoverActive) {
            boardPane.removeEventHandler(MouseEvent.MOUSE_MOVED, this::onMouseMove);
            return;
        }

        double boardX = mouseEvent.getX() - boardPane.getWidth() / 2.0;
        double boardY = mouseEvent.getY() - boardPane.getHeight() / 2.0;

        double hexSize = geometryService.hexSizeProperty().get();
        HexGridUtil.Axial axial = HexGridUtil.pixelToAxial(
            new Point2D(boardX, boardY), hexSize);

        Tile hovered = activeGameCache.getTiles().stream()
            .filter(t -> t.x() == axial.q() && t.z() == axial.r()).findFirst().orElse(null);

        if (hovered == null) {
            highlightView.setVisible(false);
            return;
        }

        highlightView.setVisible(true);

        Point2D centre = HexGridUtil.axialToPixel(
            new HexGridUtil.Axial(hovered.x(), hovered.z()), hexSize);

        highlightView.setLayoutX(
            centre.getX() + offsetX - highlightView.getFitWidth() / 2.0);
        highlightView.setLayoutY(
            centre.getY() + offsetY - highlightView.getFitHeight() / 2.0);
    }


    /**
     * set robber to random desert at start or to 0 0 0 if no desert could be found
     */
    @OnEvent("founding-roll")
    private void initRobberToDesert() {

        // check if desert exists
        Tile desert = activeGameCache.getTiles().stream()
            .filter(t -> t.type() == TileType.DESERT)
            .findFirst()
            .orElse(null);

        if (desert != null) {
            // found desert
            activeGameCache.setLastRob(new Point3D(desert.x(), desert.y(), desert.z()));
            return;
        }

        // place robber temporarely to 0 0 0
        activeGameCache.setLastRob(new Point3D(0, 0, 0));

        // subscribe to map changes
        javafx.collections.ListChangeListener<Tile> desertListener = new javafx.collections.ListChangeListener<>() {
            @Override
            public void onChanged(Change<? extends Tile> change) {
                while (change.next()) {
                    if (change.wasAdded()) {
                        for (Tile t : change.getAddedSubList()) {
                            if (t.type() == TileType.DESERT) {
                                // found desert set robber and unsubscribe
                                activeGameCache.setLastRob(new Point3D(t.x(), t.y(), t.z()));
                                activeGameCache.getTiles().removeListener(this);
                                return;
                            }
                        }
                    }
                }
            }
        };

        activeGameCache.getTiles().addListener(desertListener);
    }

    private void initRobberPopup(List<Player> candidates) {
        log.debug("RS", "Init RobberPopup with {}", candidates);

        RobberPopupComponent robberPopupComponent = appProvider.get().initAndRender(
            robberPopupComponentProvider.get(),
            Map.of("players", candidates));

        robberPopup.getContent().setAll(robberPopupComponent);

        double x = appProvider.get().stage().getX()
            + (appProvider.get().stage().getWidth() - robberPopupComponent.getWidth()) / 2.0;
        double y = appProvider.get().stage().getY()
            + (appProvider.get().stage().getHeight() - robberPopupComponent.getHeight()) / 2.0;

        robberPopup.setAutoHide(false);
        robberPopup.show(appProvider.get().stage(), x, y);
    }

    private void updateRobberPos() {
        Point3D rob = activeGameCache.getLastRob();
        if (rob != null) {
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
    private void moveRobberPos(Tile tile) {
        // only do if a replacement of robber is requested
        if (this.placeRobber) {
            log.debug("RS", "Try to move Robber to: {}", tile);

            if (tile.x() == this.robberPosX && tile.y() == this.robberPosY
                && tile.z() == this.robberPosZ) {
                log.info("RS", "Robber was placed on previous position!");
                return; // return and keep placeRobber flag to true so user can choose another tile
            }

            // get list of possible targets
            List<Player> players = HexGridUtil.adjacentOwners(tile, activeGameCache);

            if (players == null || players.isEmpty()) {
                log.info("RS",
                    "Tile for new Robber position had no neighbouring player! Place anyway.");
                activeGameService.robPlayer(null, tile.x(), tile.y(), tile.z());
                finishRob();
                return;
            }

            // remove the own player
            String ownPlayerID = this.activeGameCache.getCurrentPlayerProperty().get().userId();
            players.removeIf(p -> ownPlayerID.equals(p.userId()));

            if (players.isEmpty()) {
                log.info("RS",
                    "Tile for new Robber position had only the user itself as a neighbour! Place anyway.");
                activeGameService.robPlayer(null, tile.x(), tile.y(), tile.z());
                finishRob();
                return;
            }

            if (players.size() == 1) {
                // there is only one other player available, choose them
                log.info("RS", "Rob the only player " + players.getFirst().userId());
                activeGameService.robPlayer(players.getFirst().userId(),
                    tile.x(), tile.y(), tile.z());
                finishRob();
            } else {
                // there are multiple players to choose from

                log.info("RS", "There are multiple players to rob from: " + players);
                // set position
                this.activeGameCache.setLastRob(new Point3D(tile.x(), tile.y(), tile.z()));

                // disable further robbing
                finishRob();

                // open popup
                initRobberPopup(players);
            }
        }
    }

    private void finishRob() {
        log.info("RS", "finished Rob");
        this.placeRobber = false;
        this.highlightView.setVisible(false);
        boardPane.removeEventHandler(MouseEvent.MOUSE_MOVED, this::onMouseMove);
        this.hoverActive = false;
    }

    /**
     * Called once per resize from BoardService.  Keeps sprite in sync with current hex-size and
     * board offsets.
     */
    public void updateLayout(double hexSize, double offX, double offY) {

        // remember offsets for later re-use
        this.offsetX = offX;
        this.offsetY = offY;

        // scale robber sprite
        double robberSize = hexSize * 14;
        robberView.setFitWidth(robberSize);
        robberView.setFitHeight(robberSize);

        // scale highlight image (roughly one hex)
        double hlSize = hexSize * 14;
        highlightView.setFitWidth(hlSize * 0.9); // correction for not squareness
        highlightView.setFitHeight(hlSize);

        // reposition with the new parameters
        drawRobber();
    }

    /**
     * redraw the position of the robber this function will completely re-render the map
     */
    public void drawRobber() {

        double hexSize = geometryService.hexSizeProperty().get();

        Point2D rel = HexGridUtil.axialToPixel(
            new HexGridUtil.Axial(this.robberPosX, this.robberPosZ), hexSize);

        // centre sprite on hex midpoint using stored offsets
        robberView.setLayoutX(rel.getX() + offsetX - robberView.getFitWidth() / 2.0);
        robberView.setLayoutY(rel.getY() + offsetY - robberView.getFitHeight() / 2.0);

        robberView.setVisible(true);
    }

    public void clean() {
        log.info("RS", "Cleanup called");
        activeGameService.removeDispatcher(this);
        boardPane.removeEventHandler(MouseEvent.MOUSE_MOVED, this::onMouseMove);
        boardPane.removeEventHandler(MouseEvent.MOUSE_CLICKED, this::onBoardClick);
        activeGameCache.setRobberDrawCallback(null);
    }

}
