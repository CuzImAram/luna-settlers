package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.services.REST.GameMembersService;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;
import javax.inject.Provider;
import java.util.Map;

@Component(view = "GamesComponent.fxml")
public class GamesComponent extends HBox {

    @FXML
    Label gameNameLabel;

    @FXML
    Button joinGameButton;

    @Inject
    FulibFxApp app;

    @Inject
    Provider<JoinGameComponent> joinGameComponentProvider;

    @Inject
    GameMembersService gameMembersService;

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

    @FXML
    public void handleJoinGameButton() {
        JoinGameComponent joinGameComponent = joinGameComponentProvider.get();
        app.initAndRender(joinGameComponent, Map.of("game", game));
        overlayPane.getChildren().add(joinGameComponent);

    }
}
