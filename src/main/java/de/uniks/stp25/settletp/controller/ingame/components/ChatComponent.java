package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.services.REST.MessageService;
import de.uniks.stp25.settletp.services.UserCache;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.ListChangeListener;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

@Component(view = "ChatComponent.fxml")
public class ChatComponent extends VBox {

    public static final AppLogger log = AppLogger.of(ChatComponent.class);

    @FXML
    private ScrollPane scrollPane;
    @FXML
    private VBox messageListPane;
    @FXML
    private TextField messageField;
    @FXML
    private Button sendImageButton;

    @Inject
    public FxFor fxFor;

    @Inject
    public Subscriber subscriber;

    @Inject
    public Provider<ChatMessageComponent> messageComponentProvider;

    @Param("game")
    public Game game;
    @Param("userCache")
    public UserCache userCache;

    private final ObservableList<Message> messages = FXCollections.observableArrayList();

    @Inject
    public ChatComponent() {

    }

    @Inject
    public MessageService messageService;

    @Inject
    public WebSocketClient webSocketClient;

    @OnRender
    public void onRender() {
        // Ensure scrollPane auto-scrolls to bottom on new messages
        messages.addListener((ListChangeListener<Message>) change -> {
            while (change.next()) {
                if (change.wasAdded()) {
                    Platform.runLater(() -> scrollPane.setVvalue(1.0));
                }
            }
        });
        // Dynamic rendering of messages
        subscriber.subscribe(
            fxFor.of(
                messageListPane,
                messages,
                messageComponentProvider,
                Map.of("userCache", userCache),
                (node, item) -> {
                    log.debug("GameLobby", "Rendering message (id:{}) with content: {}", item._id(),
                        item.body());
                }).disposable()
        );
        // Initial load via REST
        messages.clear();
        subscriber.subscribe(
            messageService.getMessages("games", game._id())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    messages::addAll,
                    err -> System.err.println("Error loading messages: " + err)
                )
        );
        // WebSocket synchronization
        subscriber.subscribe(
            webSocketClient.listen("games." + game._id() + ".messages.*.*", Message.class)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(this::handleEvent, this::handleError)
        );
        // Send on Enter or button click
        messageField.setOnAction(e -> sendMessage());
        sendImageButton.setOnAction(e -> sendMessage());
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

    /**
     * Handle incoming WebSocket events for messages.
     */
    private void handleEvent(Event<Message> evt) {
        String evtName = evt.event;
        Message m = evt.data;
        if (evtName.endsWith(".created")) {
            messages.add(m);
        } else if (evtName.endsWith(".updated")) {
            for (int i = 0; i < messages.size(); i++) {
                if (messages.get(i)._id().equals(m._id())) {
                    messages.set(i, m);
                    break;
                }
            }
        } else if (evtName.endsWith(".deleted")) {
            messages.removeIf(x -> x._id().equals(m._id()));
        }
    }

    /**
     * Handle WebSocket errors.
     */
    private void handleError(Throwable err) {
        System.err.println("WebSocket error: " + err);
    }

    /**
     * Send a new chat message via REST and rely on WebSocket for updates.
     */
    private void sendMessage() {
        String content = messageField.getText().trim();
        if (content.isEmpty()) {
            return;
        }
        Disposable d = messageService.createMessage("games", game._id(), content)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(
                sent -> {
                },
                err -> System.err.println("Error sending message: " + err)
            );
        subscriber.subscribe(d);
        messageField.clear();
    }
}