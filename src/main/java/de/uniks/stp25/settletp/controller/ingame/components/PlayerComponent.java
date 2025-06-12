package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.util.ControllerUtil.createColorAdjustFromHex;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.util.AvatarUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "PlayerComponent.fxml")
public class PlayerComponent extends StackPane {

    @FXML
    private Label playerNameLabel;
    @FXML
    private ImageView playerAvatarImage;
    @FXML
    private Label resourceCountLabel;
    @FXML
    private ImageView backgroundImage;

    @Inject
    public ActiveGameCache activeGameCache;


    @Param("player")
    Player player;

    @Param("user")
    User user;

    @Inject
    public PlayerComponent() {}

    @OnRender
    public void renderPlayer() {
        playerNameLabel.setText(user.name());
        playerAvatarImage.setImage(AvatarUtil.loadAvatar(user.avatar(), 100, 100));
        if(player.resources() != null)
            resourceCountLabel.setText(player.resources().values().stream().mapToInt(Integer::intValue).sum() + "");
        else
            resourceCountLabel.setText("0");

        if(player.color().startsWith("#"))
            backgroundImage.setEffect(createColorAdjustFromHex(player.color()));
    }

}
