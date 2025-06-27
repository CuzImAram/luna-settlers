package de.uniks.stp25.settletp.controller.gameover.components;

import de.uniks.stp25.settletp.model.User;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import org.fulib.fx.annotation.controller.Component;

import javax.inject.Inject;

@Component(view = "PlayerListComponent.fxml")
public class PlayerListComponent extends HBox {

    @FXML
    private ListView<User> playerListView;

    @Inject
    public PlayerListComponent() {
    }
}
