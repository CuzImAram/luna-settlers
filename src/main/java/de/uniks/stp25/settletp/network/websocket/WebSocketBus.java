package de.uniks.stp25.settletp.network.websocket;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.function.Consumer;
import java.util.function.Predicate;

@Singleton
public class WebSocketBus {

    private final WebSocketClient webSocketClient;
    private final Subscriber subscriber;

    private static final AppLogger APP_LOGGER = AppLogger.of(WebSocketBus.class);

    private final CompositeDisposable compositeDisposable = new CompositeDisposable();
    private final Observable<Event<User>> userEvents;
    private final Observable<Event<Message>> messageEvents;
    private final Observable<Event<Friend>> friendEvents;
    private final Observable<Event<Group>> groupEvents;
    private final Observable<Event<Game>> gameEvents;
    private final Observable<Event<Member>> memberEvents;
    private final Observable<Event<Message>> gameMessageEvents;



    @Inject
    public WebSocketBus(WebSocketClient webSocketClient, Subscriber subscriber) {
        this.webSocketClient = webSocketClient;
        this.subscriber = subscriber;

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
        compositeDisposable.clear();
    }


}
