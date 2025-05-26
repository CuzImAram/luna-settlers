package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Group;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.GroupsService;
import de.uniks.stp25.settletp.services.REST.MessageService;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javafx.animation.TranslateTransition;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.geometry.Pos;
import javafx.scene.text.Text;
import javafx.util.Duration;

import javax.inject.Inject;
import javax.inject.Provider;

import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.ControllerManager;
import org.fulib.fx.controller.Subscriber;

@Component(view = "DirectMessageComponent.fxml")
public class DirectMessageComponent extends AnchorPane {

    @Inject
    App app;
    @FXML
    private AnchorPane root;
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

    @Inject
    WebSocketClient webSocketClient;

    @Inject
    GroupsService groupsService;

    @Inject
    TokenProvider tokenProvider;

    private boolean chatVisible = false;
    public final Region clickBlocker = new Region();
    private StackPane parentRoot;

    @Param("chatPartner")
    User chatPartner;
    @Param("newMessages")
    ObservableList<User> newMessages;

    @Inject
    public DirectMessageComponent() {
        this.setStyle("-fx-background-color: #FFFFFF;");
    }

    @Inject
    MessageComponent messageComponent;

    @Inject
    public FxFor fxFor;

    @Inject
    Provider<MessageComponent> messageComponentProvider;

    @Inject
    public Subscriber subscriber;

    @Inject
    ControllerManager controllerManager;

    @Inject
    MessageService messageService;

    boolean atBottom = false;

    private String groupID = null;

    ObservableList<Message> messages = FXCollections.observableArrayList();

    private final Set<String> subscribedGroups = new HashSet<>();


    @OnRender
    public void render() {
        chatPartnerName.setText(chatPartner.name());
        sendButton.setOnMouseClicked(this::writeMessage);
        sendFRButton.setOnMouseClicked(this::handleSendFriendRequest);
        scrollPane.setVvalue(1.0);
        scrollPane.setOnScroll(event -> {
            atBottom = scrollPane.getVvalue() != 0;
        });
    }

    private void handleSendFriendRequest(MouseEvent mouseEvent) {

    }

    public void prepare(StackPane root) {
        this.parentRoot = root;
        createClickBlocker(root);
        setTranslateX(prefWidth(-1));
        setVisible(false);
        setManaged(false);
        root.getChildren().add(this);
        closeButton.setOnAction(this::handleCloseChat);
        subscriber.subscribe(
                fxFor.of(
                        messageContainer,
                        messages,
                        messageComponentProvider,
                        (messageComponent, message) -> messageComponent.groupId = this.groupID
                ).disposable()
        );

        openMenu();
    }

    private void loadMessagesForGroup(Group group) {
        subscriber.subscribe(messageService.getMessages("groups", group._id())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(messagesRes -> {
                    Platform.runLater(() -> {
                        messages.clear();
                        messages.addAll(messagesRes);
                    });
                    subscribeToGroupMessages(group._id());
                }, Throwable::printStackTrace));
    }

    private void createDirectMessageGroup() {
        List<String> members = List.of(chatPartner._id(), tokenProvider.getCurrentUser()._id());
        String name = tokenProvider.getCurrentUser().name() + "-" + chatPartner.name();

        subscriber.subscribe(groupsService.createGroup(name, members)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(grp -> {
                    groupID = grp._id();
                    subscribeToGroupMessages(grp._id());
                }, Throwable::printStackTrace));
    }

    private void subscribeToGroupMessages(String groupId) {
        if (!subscribedGroups.add(groupId)) {
            // Already subscribed
            return;
        }

        subscriber.subscribe(webSocketClient
                .listen("groups." + groupId + ".messages.*.*", Message.class)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(msgEvt -> {
                    if (msgEvt == null) {
                        return;
                    }

                    if (msgEvt.event.endsWith(".created")) {
                        boolean alreadyPresent = messages.stream()
                                .anyMatch(m -> m._id().equals(msgEvt.data._id()));

                        if (!alreadyPresent) {
                            Platform.runLater(() -> {
                                try {
                                    messages.add(msgEvt.data);
                                } catch (IllegalArgumentException e) {
                                    System.err.println(
                                            "Tried to add duplicate message: " + msgEvt.data._id());
                                }
                            });
                        }
                    } else if (msgEvt.event.endsWith(".updated")) {
                        for (int i = 0; i < messages.size(); i++) {
                            if (messages.get(i)._id().equals(msgEvt.data._id())) {
                                messages.set(i, msgEvt.data);
                                break;
                            }
                        }
                    } else if (msgEvt.event.endsWith(".deleted")) {
                        messages.removeIf(m -> m._id().equals(msgEvt.data._id()));
                    } else {
                        System.out.println("Unknown event: " + msgEvt.event);
                    }
                }, Throwable::printStackTrace));
    }

    private void handleCloseChat(ActionEvent actionEvent) {
        closeMenu();
    }


    private void createClickBlocker(StackPane pane) {
        if (!pane.getChildren().contains(clickBlocker)) {
            clickBlocker.setStyle("-fx-background-color: rgba(0, 0, 0, 0.0);");
            clickBlocker.setMouseTransparent(true);
            clickBlocker.setPickOnBounds(true);
            // Allow layout to size the blocker so it covers the full pane
            clickBlocker.setManaged(true);
            clickBlocker.prefWidthProperty().bind(pane.widthProperty());
            clickBlocker.prefHeightProperty().bind(pane.heightProperty());

            clickBlocker.setOnMouseClicked(event -> {
                if (!this.getBoundsInParent().contains(event.getX(), event.getY())) {
                    closeMenu();
                }
            });

            pane.getChildren().add(clickBlocker);
        }
    }

    private void openMenu() {

        // Fill full height of parent
        this.prefHeightProperty().bind(parentRoot.heightProperty());
        this.maxHeightProperty().bind(parentRoot.heightProperty());
        this.minHeightProperty().bind(parentRoot.heightProperty());

        // Set width to 50% of parent width
        this.prefWidthProperty().bind(parentRoot.widthProperty().multiply(0.5));
        this.maxWidthProperty().bind(parentRoot.widthProperty().multiply(0.5));
        this.minWidthProperty().bind(parentRoot.widthProperty().multiply(0.5));

        // Align to top-right
        StackPane.setAlignment(this, Pos.TOP_RIGHT);

        // Start off-screen by its own width
        // this.translateXProperty().bind(this.prefWidthProperty());

        clickBlocker.setMouseTransparent(false);
        clickBlocker.toFront();
        this.toFront();

        this.setTranslateY(0);
        this.setVisible(true);
        this.setManaged(true);
        // Position off-screen by its width
        this.setTranslateX((double) this.getPrefWidth());

        TranslateTransition slideIn = new TranslateTransition(Duration.millis(200), this);
        slideIn.setToX(0);
        slideIn.play();
        subscriber.subscribe(groupsService.getGroups()
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(groups -> {
                    boolean found = false;
                    for (Group group : groups) {
                        List<String> members = group.members();
                        if (members.size() == 2
                                && members.contains(chatPartner._id())
                                && members.contains(tokenProvider.getCurrentUser()._id())) {
                            found = true;
                            groupID = group._id();
                            loadMessagesForGroup(group);
                            break;
                        }
                    }
                    if (!found) {
                        createDirectMessageGroup();
                    }
                }, Throwable::printStackTrace)
        );
        this.chatVisible = true;
    }

    private void closeMenu() {
        clickBlocker.setMouseTransparent(true);

        TranslateTransition slideOut = new TranslateTransition(Duration.millis(200), this);
        this.setTranslateX(this.getPrefWidth());
        slideOut.setOnFinished(e -> {
            this.setVisible(false);
            this.setManaged(false);
        });
        slideOut.play();
        subscribedGroups.clear();
        subscriber.dispose();
        this.parentRoot.getChildren().remove(clickBlocker);
        this.parentRoot.getChildren().remove(this);
        this.newMessages.removeIf(m -> m._id().equals(chatPartner._id()));
        this.chatVisible = false;
    }

    private void writeMessage(MouseEvent mouseEvent) {
        if (messageField.getText().isEmpty()) {
            return;
        }
        String content = messageField.getText();
        postMessage(content);
        messageField.clear();
    }

    public void postMessage(String content) {
        subscriber.subscribe(
                this.messageService.createMessage("groups", groupID, content)
                        .observeOn(FulibFxApp.FX_SCHEDULER)
                        .subscribe(
                                message -> {
                                    System.out.println("Message sent: " + message);
                                }
                        )
        );
    }
}