package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.SubComponent;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.controller.ControllerManager;
import org.fulib.fx.controller.Subscriber;


import javax.inject.Inject;
import javax.inject.Provider;
import java.util.Map;

@Controller(view = "DirectChatView.fxml")
public class DirectMessageController extends SimpleController {
    @Inject
    App app;

    public ImageView profileImage;
    public Text chatPartnerName;
    public ImageView statusIcon;
    public ImageView sendFRButton;
    public ScrollPane scrollPane;
    public VBox messageContainer;
    public TextField messageField;
    public Button sendButton;
    public ImageView sendIcon;

    @Inject
    public DirectMessageController() {}

    @Inject
    MessageComponent messageComponent;

    @Inject
    Provider<MessageComponent> messageComponentProvider;

    @Inject
    Subscriber subscriber;

    @Inject
    ControllerManager controllerManager;


    @OnRender
    public void onRender() {
        addMessage("Hello, how are you?", "10:00 AM", true);
        addMessage("Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet. Lorem ipsum dolor sit amet, consetetur sadipscing elitr, sed diam nonumy eirmod tempor invidunt ut labore et dolore magna aliquyam erat, sed diam voluptua. At vero eos et accusam et justo duo dolores et ea rebum. Stet clita kasd gubergren, no sea takimata sanctus est Lorem ipsum dolor sit amet.", "10:01 AM", false);
    }

    public void addMessage(String messageText, String timeText, boolean isOwnMessage) {
        MessageComponent messageComponent = app.initAndRender(
                messageComponentProvider.get(),
                Map.of("message", messageText, "time", timeText)
        );

        messageComponent.setMessage(messageText, timeText);

        // Wrap messageComponent in an HBox for alignment
        HBox wrapper = new HBox(messageComponent);
        wrapper.setMaxWidth(Double.MAX_VALUE); // allow it to grow

        if (isOwnMessage) {
            wrapper.setAlignment(Pos.CENTER_RIGHT);
        } else {
            wrapper.setAlignment(Pos.CENTER_LEFT);
        }

        messageContainer.getChildren().add(wrapper);

        // Scroll to bottom
        scrollPane.layout();
        scrollPane.setVvalue(1.0);
    }
}
