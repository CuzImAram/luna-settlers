package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.ControllerManager;

import javax.inject.Inject;
import javax.inject.Provider;
import java.util.HashMap;
import java.util.Map;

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


    @Inject
    public ControllerManager controllerManager;
    @Inject
    public Provider<DirectMessageComponent> directMessageControllerProvider;
    @Inject
    public FulibFxApp app;

    @Param("item")
    public User user;

    @Inject
    TokenProvider tokenProvider;
    @Param("overlayPane")
    public StackPane overlayPane;

    @Inject
    public MenuUserComponent() {
    }

    private final Map<String, DirectMessageComponent> directMessages = new HashMap<>();

    @OnRender
    public void render() {
        username.setText(user.name());
        chatButton.setText("Chat");
        chatButton.setOnMouseClicked(this::handleOpenChatWithUser);

        // preload component
        directMessages.put(user._id(), app.initAndRender(directMessageControllerProvider.get(), Map.of("chatPartner", user)));
    }

    private void handleOpenChatWithUser(MouseEvent mouseEvent) {
       DirectMessageComponent directMessageComponent = app.initAndRender(directMessageControllerProvider.get(),
               Map.of("chatPartner", user));

       directMessageComponent.prepare(this.overlayPane, chatButton);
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
