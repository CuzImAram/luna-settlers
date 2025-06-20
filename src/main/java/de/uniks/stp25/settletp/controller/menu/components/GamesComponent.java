package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.services.rest.GameMembersService;
import java.util.Map;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "GamesComponent.fxml")
public class GamesComponent extends HBox {

    @FXML
    HBox componentContainer;
    @FXML
    Label gameNameLabel;

    @FXML
    Button joinGameButton;

    @Inject
    public FulibFxApp app;

    @Inject
    public Provider<JoinGameComponent> joinGameComponentProvider;

    @Inject
    public GameMembersService gameMembersService;

    @Param("item")
    public Game game;
    @Param("overlayPane")
    public StackPane overlayPane;

    @Inject
    public GamesComponent() {
    }

    @OnRender
    public void render() {
        gameNameLabel.setText(game.name());
    }

    /**
     * creates a popup, when hovering over the component
     */
    @OnRender
    public void popup() {
        String player = (game.members() == 1) ? " player" : " players";
        String started = game.started() ? " running" : " open";
        String message = "game " + started + "\n with " + game.members() + player;
        Tooltip tt = new Tooltip(message);
        Tooltip.install(gameNameLabel, tt);
    }

    /**
     * makes the button visible, when the mouse is hovering over it
     */
    @OnRender
    public void buttonVisibility() {
        componentContainer.setOnMouseEntered(e -> {
            if (!game.started()) {
                joinGameButton.setVisible(true);
            }
        });
        componentContainer.setOnMouseExited(e -> joinGameButton.setVisible(false));
    }

    /**
     * joins the game when the join button is clicked
     */
    @FXML
    public void handleJoinGameButton() {
        if (!game.started()) {
            joinGame();
        }
    }

    /**
     * joins the game when the component is double-clicked
     */
    @FXML
    public void handleMouseClicked() {
        if (!game.started()) {
            joinGame();
        }
    }

    /**
     * joins the game
     */
    private void joinGame() {
        JoinGameComponent joinGameComponent = joinGameComponentProvider.get();
        app.initAndRender(joinGameComponent, Map.of("game", game));
        overlayPane.getChildren().add(joinGameComponent);
        // Ensure the new component gets keyboard focus
        Platform.runLater(joinGameComponent.passwordField::requestFocus);
    }
}
