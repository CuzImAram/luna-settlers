package de.uniks.stp25.settletp.controller.gameover.components;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.services.rest.GameOverCache;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AvatarUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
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
        user = gameOverCache.getUsers().get(player.userId());

        playerNameLabel.setText(user.name());
        playerNameLabel.setTextFill(Color.WHITE);
        playerNameLabel.setFont(Font.font(25));

        profileImageView.setImage(AvatarUtil.loadAvatar(user.avatar(), 100, 100));
        victoryPointsLabel.setText(player.victoryPoints() + "");

        placedLabel.setText((place + 1) + ".");
    }
}
