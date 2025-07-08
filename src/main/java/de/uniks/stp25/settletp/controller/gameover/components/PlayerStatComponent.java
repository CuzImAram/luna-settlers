package de.uniks.stp25.settletp.controller.gameover.components;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.services.rest.*;
import de.uniks.stp25.settletp.util.*;
import javafx.application.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javax.inject.*;

import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;
import org.fulib.fx.controller.*;

@Component(view = "PlayerStatComponent.fxml")
public class PlayerStatComponent extends HBox {

    @FXML
    public Label placedLabel;
    @FXML
    public ImageView profileImageView;
    @FXML
    public Text playerNameLabel;
    @FXML
    public Label victoryPointsLabel;

    @Inject
    Subscriber subscriber;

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
        subscriber.subscribe(
            userService.getUserById(player.userId()).subscribe(user -> {
                Platform.runLater(() -> {
                    playerNameLabel.setText(user.name());
                    profileImageView.setImage(AvatarUtil.loadAvatar(user.avatar(), 100, 100));
                    victoryPointsLabel.setText(player.victoryPoints() + "");
                    placedLabel.setText((place + 1) + ".");



                    // if the component of this player displays the winner, fill the text yellow
                    if (gameOverCache.getState().get().winner().equals(player.userId())) {
                        playerNameLabel.getStyleClass().add("player-card-name-winning");
                        victoryPointsLabel.setStyle("-fx-text-fill: #FFD700;");
                        placedLabel.setStyle("-fx-text-fill: #FFD700;");
                    }
                });
            }));
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }
}
