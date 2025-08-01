package de.uniks.stp25.settletp.network.websocket;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyString;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Friend;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Group;
import de.uniks.stp25.settletp.model.HarborTemplate;
import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.Message;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.Point3D;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.core.Observable;
import java.util.List;
import javafx.embed.swing.JFXPanel;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class WebSocketBusTest {

    WebSocketBus bus;
    WebSocketClient webSocketClient;
    Subscriber subscriber;

    @BeforeAll
    static void initToolkit() {
        try {
            // Initializes JavaFX Toolkit to prevent IllegalStateException when Platform.runLater is used
            new JFXPanel();
        } catch (Exception ignored) {
        }
    }

    @BeforeEach
    void setUp() {
        // Ensure that the FulibFxApp scheduler is set during unit tests so that calling
        // observeOn(FulibFxApp.FX_SCHEDULER) does not result in a NullPointerException.
        try {
            java.lang.reflect.Field field = org.fulib.fx.FulibFxApp.class.getDeclaredField(
                "FX_SCHEDULER");
            field.setAccessible(true);
            field.set(null, io.reactivex.rxjava3.schedulers.Schedulers.trampoline());
            System.out.println("FX_SCHEDULER set to: " + org.fulib.fx.FulibFxApp.FX_SCHEDULER);
        } catch (NoSuchFieldException | IllegalAccessException ignored) {
            // Field not present – continue with default behaviour.
        }

        bus = new WebSocketBus();
        webSocketClient = mock(WebSocketClient.class);
        subscriber = mock(Subscriber.class);

        bus.webSocketClient = webSocketClient;
        bus.subscriber = subscriber;

        when(webSocketClient.listen(anyString(), eq(User.class)))
            .thenReturn(Observable.just(new Event<>("users.created",
                new User("id", "Hans", "online", "now", "now", "avatar.png"))));

        when(webSocketClient.listen(anyString(), eq(Message.class)))
            .thenReturn(Observable.just(new Event<>("messages.created",
                new Message("now", "now", "id", "Hans", "Hallo Welt"))));

        when(webSocketClient.listen(anyString(), eq(Friend.class)))
            .thenReturn(Observable.just(new Event<>("friends.created",
                new Friend("now", "now", "id", "Hans", "Moritz", "pending"))));

        when(webSocketClient.listen(anyString(), eq(Group.class)))
            .thenReturn(Observable.just(new Event<>("groups.created",
                new Group("now", "now", "id", "Team", List.of("Hans", "Moritz")))));

        when(webSocketClient.listen(anyString(), eq(Game.class)))
            .thenReturn(Observable.just(new Event<>("games.created",
                new Game("now", "now", "id", "Space Settlers", "Hans", 3, false, null))));

        when(webSocketClient.listen(anyString(), eq(Member.class)))
            .thenReturn(Observable.just(new Event<>("members.created",
                new Member("now", "now", "gameId", "Hans", true, "blue", false))));

        when(webSocketClient.listen(anyString(), eq(Move.class)))
            .thenReturn(Observable.just(new Event<>("moves.created",
                new Move("id", "now", "gameId", "Hans", "build",
                    5, "buildingId", null,
                    java.util.Map.of(Resources.BRICK, 2), "Moritz", null))));

        when(webSocketClient.listen(anyString(), eq(de.uniks.stp25.settletp.model.Map.class)))
            .thenReturn(Observable.just(new Event<>("map.updated",
                new de.uniks.stp25.settletp.model.Map("gameId", java.util.List.of(),
                    java.util.List.of()))));

        when(webSocketClient.listen(anyString(), eq(State.class)))
            .thenReturn(Observable.just(new Event<>("state.updated",
                new State("now", "gameId", List.of(), new Point3D(0, 0, 0),
                    "Hans", "Moritz"))));

        when(webSocketClient.listen(anyString(), eq(Player.class)))
            .thenReturn(Observable.just(new Event<>("players.updated",
                new Player("gameId", "Hans", "blue", true,
                    4, java.util.Map.of(Resources.BRICK, 2),
                    java.util.Map.of(BuildingEnum.SETTLEMENT, 1), 5, 3,false, false,
                    java.util.Map.of(Resources.BRICK, -1), null, 0))));

        when(webSocketClient.listen(anyString(), eq(Building.class)))
            .thenReturn(Observable.just(new Event<>("buildings.updated",
                new Building(0, 0, 0, "id", 2,
                    BuildingEnum.SETTLEMENT, "gameId", "Hans"))));

        when(webSocketClient.listen(anyString(), eq(MapTemplate.class)))
            .thenReturn(Observable.just(new Event<>("mapTemplates.created",
                new MapTemplate("now", "now", "id", "Template1", "default_icon", "Test template description", "Hans", 0,
                    List.of(), List.of(new HarborTemplate(0, 0, 0, 1, Resources.BRICK))))));
    }

    @Test
    void testInitConnectionAndDispose() {
        bus.initConnection();

        System.out.println("userEvents null? " + (bus.userEvents(e -> true) == null));
        System.out.println("messageEvents field null? " + (bus.messageEvents(e -> true) == null));

        System.out.println("INIT_DONE");

        System.out.println("Observable class: " + bus.userEvents(e -> true).getClass());

        System.out.println("FX_SCHEDULER: " + org.fulib.fx.FulibFxApp.FX_SCHEDULER);
        System.out.println("UserEvents observable: " + bus.userEvents(e -> true));
        bus.initConnection();

        verify(subscriber, times(13)).subscribe(any(io.reactivex.rxjava3.core.Observable.class));
        bus.dispose();
        verify(subscriber).dispose();
        verify(webSocketClient).close();
    }

    @Test
    void testEventFilters() {
        bus.initConnection();

        // Verify that all event streams are present and can be subscribed to without throwing.
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.userEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.messageEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.friendEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.groupEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.gameEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.memberEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.moveEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.mapEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.stateEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.playerEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.buildingEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.gameMessageEvents(evt -> true).subscribe());
        org.junit.jupiter.api.Assertions.assertDoesNotThrow(
            () -> bus.mapTemplateEvents(evt -> true).subscribe());
    }
}
