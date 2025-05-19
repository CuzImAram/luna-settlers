package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.User;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;

@Component(view = "MainLobbyPlayersComponent.fxml")
public class MainLobbyPlayersComponent extends HBox {

    @FXML
    Label onlineStatusLabel;

    @FXML
    Label nameLabel;

    @Param("player")
    public User player;

    @Inject
    public MainLobbyPlayersComponent() {
    }

    @OnRender
    public void render() {
        nameLabel.setText(player.name());
        onlineStatusLabel.setText(player.status());
    }
}
