package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.network.Event;
import de.uniks.stp25.settletp.services.rest.UserService;
import io.reactivex.rxjava3.core.Observable;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UserCacheTest {

    private BehaviorSubject<Event<User>> wsSubject;
    private UserCache userCache;

    private final User USER_A = new User("u1", "Alice", "online", "t0", "t0", null);
    private final User USER_B = new User("u2", "Bob", "offline", "t0", "t0", null);
    private final User USER_A_UPDATED =
        new User("u1", "AliceX", "away", "t0", "t1", null);
    /* --------------------------------------------------------------------- */

    @BeforeAll
    static void initFxToolkit() {
        // Eine Instanz reicht, um JavaFX in dieser JVM zu initialisieren
        new JFXPanel();
    }

    @BeforeEach
    void setUp() {
        // REST-Service stub: liefert leere Liste
        UserService userService = mock(UserService.class);
        when(userService.getUsers()).thenReturn(Observable.just(List.of()));

        wsSubject = BehaviorSubject.create();
        Subscriber subscriber = new Subscriber();

        userCache = new UserCache(userService, subscriber, wsSubject);
    }

    /* --------------------------------------------------------------------- */

    @Test
    void testCreatedEventAddsUser() {
        assertTrue(userCache.users.isEmpty());

        wsSubject.onNext(new Event<>("users.u1.created", USER_A));
        waitForFx();

        assertEquals(1, userCache.users.size());
        assertEquals("u1", userCache.users.getFirst()._id());
    }

    @Test
    void testUpdatedEventReplacesExistingUser() {
        wsSubject.onNext(new Event<>("users.u1.created", USER_A));
        waitForFx();

        wsSubject.onNext(new Event<>("users.u1.updated", USER_A_UPDATED));
        waitForFx();

        assertEquals(1, userCache.users.size());
        assertEquals("AliceX", userCache.users.getFirst().name());
        assertEquals("away", userCache.users.getFirst().status());
    }

    @Test
    void testDeletedEventRemovesUser() {
        wsSubject.onNext(new Event<>("users.u1.created", USER_A));
        wsSubject.onNext(new Event<>("users.u2.created", USER_B));
        waitForFx();

        assertEquals(2, userCache.users.size());

        wsSubject.onNext(new Event<>("users.u1.deleted", USER_A));
        waitForFx();

        assertEquals(1, userCache.users.size());
        assertEquals("u2", userCache.users.getFirst()._id());
    }

    /* --------------------------------------------------------------------- */
    /* kleine Hilfsroutine, um geplante FX-Tasks abzuarbeiten                 */
    private static void waitForFx() {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(latch::countDown);
        try {
            latch.await();
        } catch (InterruptedException ignored) {
        }
    }
}