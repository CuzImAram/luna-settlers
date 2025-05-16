package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import net.bytebuddy.asm.Advice;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;

@Component(view = "ChatUserView.fxml")
public class MenuUserComponent extends AnchorPane {

    @FXML
    private ImageView profileImage;
    @FXML
    private Text username;
    @FXML
    private VBox friendButtons;
    @FXML
    private Button addButton;
    @FXML
    private Button declineButton;
    @FXML
    private Button singleAddButton;
    @FXML
    private Button chatButton;
    @FXML
    private ImageView chatIcon;
    @FXML
    private ImageView statusIcon;

    @Param("item")
    public User user;

    @Inject
    TokenProvider tokenProvider;

    @Inject
    public MenuUserComponent() {
    }

    @OnRender
    public void render() {
        username.setText(user.name());

    }

    private void handleAddFriend() {

    }

    private void handleDeclineRequest() {

    }



    private void handleSendRequest() {

    }

    private void handleOpenChat() {

    }
}
