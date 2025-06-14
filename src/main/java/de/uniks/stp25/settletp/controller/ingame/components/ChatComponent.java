package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;
import static de.uniks.stp25.settletp.util.ControllerUtil.subscribeEvent;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.MessageService;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Comparator;
import java.util.Map;
import java.util.function.BooleanSupplier;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ListView;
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

    @Inject
    FulibFxApp app;

    @Inject
    public FxFor fxFor;
    @Inject
    public Subscriber subscriber;
    @Inject
    public Provider<ChatMessageComponent> messageComponentProvider;
    @Inject
    public MessageService messageService;
    @Inject
    WebSocketBus webSocketBus;

    @FXML
    private ListView<Message> messageListView;
    @FXML
    private TextField messageField;
    @FXML
    private Button sendButton;

    @Param("gameID")
    public String gameID;
    @Param("notifyForNewMessages")
    public Runnable notifyForNewMessages;

    private final ObservableList<Message> messages = FXCollections.observableArrayList();
    private boolean transparentBackground;

    @Inject
    public ChatComponent() {

    }

    @OnRender
    public void onRender() {
        messages.clear();
        subscriber.subscribe(
            messageService.getMessages("games", gameID)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    messages::addAll,
                    err -> System.err.println("Error loading messages: " + err)
                )
        );
        // WebSocket synchronization
        subscriber.subscribe(
            subscribeEvent(
                this.webSocketBus.gameMessageEvents(gameMsgEvent -> gameMsgEvent.event().contains(this.game._id())),
                addEvt -> messages.add(addEvt.data()),
                updateEvt -> {
                    messages.removeIf(m -> m._id().equals(updateEvt.data()._id()));
                    messages.add(updateEvt.data());
                },
                removeEvt -> messages.removeIf(m -> m._id().equals(removeEvt.data()._id())),
                error -> log.error("WS", "WebSocket error", error)
            )
        );
        // Send on Enter or button click
        messageField.setOnAction(e -> sendMessage());
        sendButton.setOnAction(e -> sendMessage());

        // set own opacity to 1% so clicks can be intercepted
        this.setStyle("-fx-background-color: rgba(0,0,0,0.01)");
    }

    @OnRender(1)
    public void renderMessages() {
        configureListView((App) app,
            messageListView,
            messages,
            message -> app.initAndRender(messageComponentProvider.get(),
                Map.of("item", message, "gameID", gameID, "layout",
                    (BooleanSupplier) this::getTransparentBackground)),
            Comparator.comparing(Message::createdAt),
            true
        );
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

    /**
     * Handle incoming WebSocket events for messages.
     */
    private void handleEvent(Event<Message> evt) {
        String evtName = evt.event();
        Message m = evt.data();
        if (evtName.endsWith(".created")) {
            messages.add(m);
            // notify so new message is received
            this.notifyForNewMessages.run();
        } else if (evtName.endsWith(".updated")) {
            messages.removeIf(x -> x._id().equals(m._id()));
            messages.add(m);
        } else if (evtName.endsWith(".deleted")) {
            messages.removeIf(x -> x._id().equals(m._id()));
        }
    }


    /**
     * Send a new chat message via REST and rely on WebSocket for updates.
     */
    private void sendMessage() {
        String content = messageField.getText().trim();
        if (content.isEmpty()) {
            return;
        }
        Disposable d = messageService.createMessage("games", gameID, content)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .subscribe(
                sent -> {
                },
                err -> System.err.println("Error sending message: " + err)
            );
        subscriber.subscribe(d);
        messageField.clear();
    }

    public void setTransparentBackground() {
        this.transparentBackground = true;
    }

    public void setRenderWithoutChatBar(boolean dontRender) {
        // change display state of chatBar dynamically
        this.messageField.setVisible(!dontRender);
        this.sendButton.setVisible(!dontRender);
    }

    public boolean getTransparentBackground() {
        return this.transparentBackground;
    }

}