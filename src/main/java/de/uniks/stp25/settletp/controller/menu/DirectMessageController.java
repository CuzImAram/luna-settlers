package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.services.REST.MessageService;
import io.reactivex.rxjava3.disposables.Disposable;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.ControllerManager;
import org.fulib.fx.controller.Subscriber;


import javax.inject.Inject;
import javax.inject.Provider;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Controller(view = "DirectChatView.fxml")
public class DirectMessageController extends SimpleController {

    @Inject
    App app;

    @FXML
    private ImageView profileImage;
    @FXML
    private Text chatPartnerName;
    @FXML
    private ImageView statusIcon;
    @FXML
    private Button closeButton;
    @FXML
    private ImageView sendFRButton;
    @FXML
    private ScrollPane scrollPane;
    @FXML
    private VBox messageContainer;
    @FXML
    private TextField messageField;
    @FXML
    private Button sendButton;
    @FXML
    private ImageView sendIcon;

    @Param("chatPartner")
    User chatPartner;

    @Inject
    public DirectMessageController() {

    }

    @Inject
    MessageComponent messageComponent;

    @Inject
    Provider<MessageComponent> messageComponentProvider;

    @Inject
    Subscriber subscriber;

    @Inject
    ControllerManager controllerManager;

    @Inject
    MessageService messageService;

    boolean atBottom = false;



    LocalDateTime time = LocalDateTime.now();
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm dd.MM");

    @OnInit
    public void initController() {
        super.init();

    }



    @OnRender
    public void onRender() {
        this.sendButton.setOnMouseClicked(this::writeMessage);
        scrollPane.setContent(messageContainer);

        // Track scroll position
        scrollPane.vvalueProperty().addListener((obs, oldVal, newVal) -> {
            double contentHeight = messageContainer.getHeight();
            double viewportHeight = scrollPane.getViewportBounds().getHeight();
            double scrollTop = newVal.doubleValue() * (contentHeight - viewportHeight);

            atBottom = (scrollTop + 1 >= contentHeight - viewportHeight);
        });

        // Auto-scroll if at bottom after content is added
        messageContainer.heightProperty().addListener((obs, oldVal, newVal) -> {
            if (atBottom) {
                Platform.runLater(() -> scrollPane.setVvalue(1.0));
            }
        });
    }

    private void writeMessage(MouseEvent mouseEvent) {
        scrollPane.setVvalue(scrollPane.getVmax()+1);
        String messageText = messageField.getText();
        String timeText = time.format(formatter).toString(); // Placeholder for actual time
        boolean isOwnMessage = true; // Placeholder for actual sender check

        addMessage(messageText, timeText, isOwnMessage);
        postMessage("groups", "681f72a077abdd1e127055a5", messageText);
        messageField.clear();
    }
    public void postMessage(String namespace, String parent, String content) {
        Disposable msg = this.messageService.createMessage(namespace, parent, content)
                .observeOn(fx_Scheduler)
                .subscribe(
                        response -> {
                            // Handle successful message sending
                            System.out.println("Message sent successfully: " + response);
                        },
                        error -> {
                            // Handle error
                            System.err.println("Error sending message: " + error.getMessage());
                        },
                        () -> {
                            // Handle completion
                            System.out.println("Message sending completed");
                        }
                );
        disposables.add(msg);
    }

    public void addMessage(String messageText, String timeText, boolean isOwnMessage) {
        MessageComponent messageComponent = app.initAndRender(
                messageComponentProvider.get(),
                Map.of("message", messageText, "time", timeText)
        );

        messageComponent.setMessage(messageText, timeText);

        HBox wrapper = new HBox(messageComponent);
        wrapper.setMaxWidth(Double.MAX_VALUE);

        wrapper.setAlignment(isOwnMessage ? Pos.CENTER_RIGHT : Pos.CENTER_LEFT);

        messageContainer.getChildren().add(wrapper);

        // Only scroll if previously at bottom
        if (atBottom) {
            Platform.runLater(() -> scrollPane.setVvalue(1.0));
        }
    }
}
