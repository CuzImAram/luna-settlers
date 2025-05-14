package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

@Controller(view = "ChatUserView.fxml")
public class UserViewController extends SimpleController {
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

    @OnInit
    public void init() {
        // Initialize the view with user data
        // For example, set the profile image and username
        // You can use webSocketClient or any other service to fetch the data
        // For example:
        // loadUserData();
    }
    @OnRender
    public void render() {
        // This method is called when the view is rendered
        // You can update the UI elements here if needed
        // For example:
        // updateUserData();
    }
    @OnDestroy
    public void destroy() {
        // Clean up resources or subscriptions if needed
        // For example:
        // unsubscribeFromWebSocket();
    }
}
