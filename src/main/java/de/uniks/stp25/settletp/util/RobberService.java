package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.ingame.components.RobberPopupComponent;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.Tile;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.TileType;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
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
    App app;

    private Pane boardPane;
    private boolean placeRobber = false;
    private int robberPosX, robberPosY, robberPosZ;
    private ImageView robberView;
    private ImageView highlightView;
    private boolean hoverActive;

    // robbing popup
    private final Popup robberPopup = new Popup();
    private RobberPopupComponent robberPopupComponent;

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
        // add higlight
        boardPane.getChildren().add(highlightView);

        // subscribe to the robbers position and render him
        activeGameService.addDispatcher(this);

        // subscribe to position updates
        activeGameCache.setRobberDrawCallback(this::updateRobberPos);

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

        // check if its own players turn
        if (activeGameCache != null && activeGameCache.getCurrentPlayerProperty() != null
            && activeGameCache.getCurrentPlayerProperty().get() != null
            && activeGameCache.getCurrentMove() != null
            && activeGameCache.getCurrentMove().get() != null
            && activeGameCache.getCurrentPlayerProperty().get()
            .userId()
            .equals(activeGameCache.getCurrentMove().get().userId())) {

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

        if (!this.hoverActive) {
            // if not allowed self unsubscribe
            boardPane.removeEventHandler(MouseEvent.MOUSE_MOVED, this::onMouseMove);
            return;
        }

        // get coordinates from mouse click
        double localX = mouseEvent.getX();
        double localY = mouseEvent.getY();

        // remove centering
        double boardX = localX - boardPane.getWidth() / 2.0;
        double boardY = localY - boardPane.getHeight() / 2.0;

        // calc tile from pixel with help of axial coordinates
        double hexSize = geometryService.hexSizeProperty().get();
        HexGridUtil.Axial axial = HexGridUtil.pixelToAxial(
            new javafx.geometry.Point2D(boardX, boardY), hexSize);

        Tile hovered = activeGameCache.getTiles().stream()
            .filter(t -> t.x() == axial.q() && t.z() == axial.r()).findFirst().orElse(null);

        if (hovered == null) {
            this.highlightView.setVisible(false);
            return;
        }

        this.highlightView.setVisible(true);

        Point2D rel = HexGridUtil.axialToPixel(new HexGridUtil.Axial(hovered.x(), hovered.z()),
            hexSize);

        rel = rel.add(this.boardPane.getWidth() / 2.0, this.boardPane.getHeight() / 2.0);

        double halfW = highlightView.getBoundsInLocal().getWidth() / 2.0;
        double halfH = highlightView.getBoundsInLocal().getHeight() / 2.0;

        highlightView.setLayoutX(rel.getX() - halfW);
        highlightView.setLayoutY(rel.getY() - halfH);
    }


    /**
     * set robber to random desert at start or to 0 0 0 if no desert could be found
     */
    @OnEvent("founding-settlement-1")
    private void initRobberToDesert() {
        activeGameCache.getTiles().stream().filter(t -> t.type() == TileType.DESERT).findFirst()
            .ifPresentOrElse(desert -> activeGameCache.setLastRob(
                    new Point3D(desert.x(), desert.y(), desert.z())),
                () -> activeGameCache.setLastRob(new Point3D(0, 0, 0)));

        List<Player> players = activeGameCache.getPlayers();
        initRobberPopup(players);
    }

    private void initRobberPopup(List<Player> candidates) {
        log.debug("RS", "Init RobberPopup mit {}", candidates);

        robberPopupComponent = app.initAndRender(
            robberPopupComponentProvider.get(),
            Map.of("players", candidates));

        robberPopup.getContent().setAll(robberPopupComponent);

        double x = app.stage().getX()
            + (app.stage().getWidth() - robberPopupComponent.getWidth()) / 2.0;
        double y = app.stage().getY()
            + (app.stage().getHeight() - robberPopupComponent.getHeight()) / 2.0;

        robberPopup.setAutoHide(false);
        robberPopup.show(app.stage(), x, y);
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

            if (players != null && players.size() > 0) {
                initRobberPopup(players);
            }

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

                // currently choose the last one :)
                // TODO: make popup for choosing target
                log.info("RS", "There are multiple players to rob from: " + players);
                activeGameService.robPlayer(players.getLast().userId(),
                    tile.x(), tile.y(), tile.z());

                finishRob();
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
     * redraw the position of the robber this function will completely re-render the map
     */
    public void drawRobber() {

        this.robberView.setVisible(true);
        double halfW = robberView.getBoundsInLocal().getWidth() / 2.0;
        double halfH = robberView.getBoundsInLocal().getHeight() / 2.0;

        double size = geometryService.hexSizeProperty().get();
        Point2D rel = HexGridUtil.axialToPixel(
            new HexGridUtil.Axial(this.robberPosX, this.robberPosZ), size);

        rel = rel.add(this.boardPane.getWidth() / 2.0 - halfW,
            this.boardPane.getHeight() / 2.0 - halfH);

        log.debug("RS", "Redraw Robber position." + this.robberPosX + " " + this.robberPosY + " "
            + this.robberPosZ + " to: " + rel);

        robberView.setLayoutX(rel.getX());
        robberView.setLayoutY(rel.getY());
    }

    public void clean() {
        log.info("RS", "Cleanup called");
        activeGameService.removeDispatcher(this);
        boardPane.removeEventHandler(MouseEvent.MOUSE_MOVED, this::onMouseMove);
        boardPane.removeEventHandler(MouseEvent.MOUSE_CLICKED, this::onBoardClick);
        activeGameCache.setRobberDrawCallback(null);
    }

}
