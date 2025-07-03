package de.uniks.stp25.settletp.controller.gameover.components;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.services.rest.GameOverCache;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AvatarUtil;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;

@Component(view = "PlayerStatComponent.fxml")
public class PlayerStatComponent extends HBox {

    @FXML
    public Label placedLabel;
    @FXML
    public ImageView profileImageView;
    @FXML
    public Label playerNameLabel;
    @FXML
    public Label victoryPointsLabel;

    User user = null;

    @Inject
    UserService userService;
    @Inject
    GameOverCache gameOverCache;

    @Param("player")
    public Player player;

    @Param("place")
    public int place;

    @Inject
    public PlayerStatComponent() {
    }

    @OnRender
    public void render() {
        userService.getUserById(player.userId()).subscribe(user -> {
            Platform.runLater(() -> {
                playerNameLabel.setText(user.name());
                profileImageView.setImage(AvatarUtil.loadAvatar(user.avatar(), 100, 100));
                victoryPointsLabel.setText(player.victoryPoints() + "");
                placedLabel.setText((place + 1) + ".");

                // if the component of this player displays the winner, fill the text yellow
                if (gameOverCache.getState().get().winner().equals(player.userId())) {
                    playerNameLabel.setStyle("-fx-text-fill: #FFD700;");
                    victoryPointsLabel.setStyle("-fx-text-fill: #FFD700;");
                    placedLabel.setStyle("-fx-text-fill: #FFD700;");
                }
            });
        });
    }
}
