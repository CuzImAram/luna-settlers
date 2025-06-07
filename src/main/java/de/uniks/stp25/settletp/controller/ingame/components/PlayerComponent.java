package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.util.ControllerUtil.darkenHexColor;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.util.AvatarUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "PlayerComponent.fxml")
public class PlayerComponent extends HBox {

    @FXML
    public Label playerNameLabel;
    @FXML
    public ImageView playerAvatarImage;
    @FXML
    public Label resourceCountLabel;


    @Param("user")
    User user;

    @Inject
    public PlayerComponent() {

    }

    @OnRender
    public void renderPlayer() {
        playerNameLabel.setText(user.name());
        playerAvatarImage.setImage(AvatarUtil.loadAvatar(user.avatar(), 80, 80));
        resourceCountLabel.setText("0"); // TODO: set resourceCount

        String color = "#0e5903";
        setStyle(
            "-fx-background-color: " + color + ";" + "-fx-border-color: " + darkenHexColor(color)
                + ";");
    }

}
