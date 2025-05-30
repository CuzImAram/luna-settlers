package de.uniks.stp25.settletp.network.websocket;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.core.Observable;
import java.util.function.Predicate;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.controller.Subscriber;

@Singleton
public class WebSocketBus {

    @Inject
    WebSocketClient webSocketClient;
    @Inject
    Subscriber subscriber;

    private static final AppLogger APP_LOGGER = AppLogger.of(WebSocketBus.class);

    private Observable<Event<User>> userEvents;
    private Observable<Event<Message>> messageEvents;
    private Observable<Event<Friend>> friendEvents;
    private Observable<Event<Group>> groupEvents;
    private Observable<Event<Game>> gameEvents;
    private Observable<Event<Member>> memberEvents;
    private Observable<Event<Message>> gameMessageEvents;
    private Observable<Event<Move>> moveEvents;
    private Observable<Event<Map>> mapEvents;
    private Observable<Event<State>> stateEvents;
    private Observable<Event<Player>> playerEvents;
    private Observable<Event<Building>> buildingEvents;
    boolean initialized = false;


    @Inject
    public WebSocketBus() {
    }

    public void initConnection() {

        if (initialized) {
            APP_LOGGER.warn(
                "WS-Bus",
                "WebSocketBus is already initialized, skipping connection setup.");
            return;
        }

        //_______________ API V1 _______________

        APP_LOGGER.info("WS-Bus", "Initializing WebSocket connection...");
        this.userEvents = webSocketClient.listen("users.*.*", User.class)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .publish()
            .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to user events: {}", this.userEvents);

        this.messageEvents = webSocketClient.listen("groups.*.messages.*.*", Message.class)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .publish()
            .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to message events: {}", this.messageEvents);

        this.friendEvents = webSocketClient.listen("users.*.friends.*.*", Friend.class)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .publish()
            .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to friend events: {}", this.friendEvents);

        this.groupEvents = webSocketClient.listen("groups.*.*", Group.class)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .publish()
            .refCount();

        APP_LOGGER.info("WS-Bus", "Listening to group events: {}", this.groupEvents);

        this.gameEvents = webSocketClient.listen("games.*.*", Game.class)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .publish()
            .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to game events: {}", this.gameEvents);

        this.memberEvents = webSocketClient.listen("games.*.members.*.*", Member.class)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .publish()
            .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to member events: {}", this.memberEvents);

        this.gameMessageEvents = webSocketClient.listen("games.*.messages.*.*", Message.class)
            .observeOn(FulibFxApp.FX_SCHEDULER)
            .publish()
            .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to group message events: {}", this.gameMessageEvents);

        //_______________ API V2 _______________
        this.moveEvents = webSocketClient.listen("games.*.moves.*.created", Move.class)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .publish()
                .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to move events: {}", this.moveEvents);

        this.mapEvents = webSocketClient.listen("games.*.map.*", Map.class)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .publish()
                .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to map events: {}", this.mapEvents);

        this.stateEvents = webSocketClient.listen("games.*.state.*", State.class)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .publish()
                .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to state events: {}", this.stateEvents);
        this.playerEvents = webSocketClient.listen("games.*.players.*.*", Player.class)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .publish()
                .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to map events: {}", this.playerEvents);

        this.buildingEvents = webSocketClient.listen("games.*.buildings.*.*", Building.class)
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .publish()
                .refCount();
        APP_LOGGER.info("WS-Bus", "Listening to map events: {}", this.buildingEvents);


        subscriber.subscribe(userEvents);
        subscriber.subscribe(messageEvents);
        subscriber.subscribe(friendEvents);
        subscriber.subscribe(groupEvents);
        subscriber.subscribe(gameEvents);
        subscriber.subscribe(memberEvents);
        subscriber.subscribe(gameMessageEvents);
        subscriber.subscribe(moveEvents);
        subscriber.subscribe(mapEvents);
        subscriber.subscribe(stateEvents);
        subscriber.subscribe(playerEvents);
        subscriber.subscribe(buildingEvents);

        // set initialized to true after all events are set up
        this.initialized = true;
    }

    public Observable<Event<User>> userEvents(Predicate<Event<User>> filter) {
        return userEvents.filter(filter::test);
    }

    public Observable<Event<Message>> messageEvents(Predicate<Event<Message>> filter) {
        return messageEvents.filter(filter::test);
    }

    public Observable<Event<Friend>> friendEvents(Predicate<Event<Friend>> filter) {
        return friendEvents.filter(filter::test);
    }

    public Observable<Event<Player>> playerEvents(Predicate<Event<Player>> filter) {
        return playerEvents.filter(filter::test);
    }

    public Observable<Event<Building>> buildingEvents(Predicate<Event<Building>> filter) {
        return buildingEvents.filter(filter::test);
    }

    public Observable<Event<State>> stateEvents(Predicate<Event<State>> filter) {
        return stateEvents.filter(filter::test);
    }

    public Observable<Event<Move>> moveEvents(Predicate<Event<Move>> filter) {
        return moveEvents.filter(filter::test);
    }

    public Observable<Event<Map>> mapEvents(Predicate<Event<Map>> filter) {
        return mapEvents.filter(filter::test);
    }
    public Observable<Event<Group>> groupEvents(Predicate<Event<Group>> filter) {
        return groupEvents.filter(filter::test);
    }

    public Observable<Event<Game>> gameEvents(Predicate<Event<Game>> filter) {
        return gameEvents.filter(filter::test);
    }

    public Observable<Event<Member>> memberEvents(Predicate<Event<Member>> filter) {
        return memberEvents.filter(filter::test);
    }

    public Observable<Event<Message>> gameMessageEvents(Predicate<Event<Message>> filter) {
        return gameMessageEvents.filter(filter::test);
    }

    public void dispose() {
        APP_LOGGER.info("WS-Bus", "Disposing WebSocketBus and unsubscribing from all events");
        subscriber.dispose();
        // Close underlying WebSocket connection to stop any further server messages
        if (webSocketClient != null) {
            webSocketClient.close();
        }
        this.initialized = false;
    }


}
