package de.uniks.stp25.settletp.controller.gameover.components;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import org.fulib.fx.annotation.controller.Component;

import javax.inject.Inject;

@Component(view = "PlayerListComponent.fxml")
public class PlayerStatComponent extends HBox {

    @FXML
    private Label placedLabel;
    @FXML
    private ImageView profileImageView;
    @FXML
    private Label playerNameLabel;
    @FXML
    private Label victoryPointsLabel;

    @Inject
    public PlayerStatComponent() {
    }
}
