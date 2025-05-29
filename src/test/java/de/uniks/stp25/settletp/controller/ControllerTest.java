package de.uniks.stp25.settletp.controller;

import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import dagger.internal.Provider;
import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import javafx.stage.Stage;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Spy;
import org.mockito.Mockito;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import org.testfx.api.FxToolkit;
import org.testfx.framework.junit5.ApplicationTest;

import io.reactivex.rxjava3.core.Observable;


public class ControllerTest extends ApplicationTest {

    @Spy
    public App app = new App();
    @Spy
    public Subscriber subscriber = new Subscriber();

    protected Stage stage;
    protected TestComponent testComponent;

    protected static <T> Provider<T> spy(Provider<T> base) {
        return base;
    }

    @Override
    public void init() throws Exception {
        FxToolkit.registerStage(Stage::new);
    }

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        this.stage = stage;
        stage.setX(0);
        stage.setY(0);
        this.testComponent = (TestComponent) DaggerTestComponent
            .builder()
            .mainApp(app)
            .build();

        // default stubs for WebSocketBus
        WebSocketBus wsBus = testComponent.webSocketBus();
        if (wsBus != null) {
            Mockito.lenient().when(wsBus.gameEvents(any())).thenReturn(Observable.never());
            Mockito.lenient().when(wsBus.userEvents(any())).thenReturn(Observable.never());
            Mockito.lenient().when(wsBus.friendEvents(any())).thenReturn(Observable.never());
            Mockito.lenient().when(wsBus.groupEvents(any())).thenReturn(Observable.never());
            Mockito.lenient().when(wsBus.memberEvents(any())).thenReturn(Observable.never());
            Mockito.lenient().when(wsBus.messageEvents(any())).thenReturn(Observable.never());
            Mockito.lenient().when(wsBus.gameMessageEvents(any())).thenReturn(Observable.never());
            // also ignore init/dispose calls
            Mockito.lenient().doNothing().when(wsBus).initConnection();
            Mockito.lenient().doNothing().when(wsBus).dispose();
        }

        // ---------------------------------------------------------------------
        // Provide default stubs for TokenProvider so that access to the current
        // user or mute state does not lead to NullPointerExceptions if a test
        // forgets to mock them explicitly. Individual tests may still override
        // these stubs via Mockito.doReturn when needed.
        // ---------------------------------------------------------------------
        try {
            de.uniks.stp25.settletp.model.User dummyUser =
                new de.uniks.stp25.settletp.model.User("u0", "dummy", "offline", "0", "0", null);
            Mockito.lenient().when(testComponent.tokenProvider().getCurrentUser())
                .thenReturn(dummyUser);
            Mockito.lenient().when(testComponent.tokenProvider().isMuted())
                .thenReturn(false);

            // stub UserService.setStatus to prevent NPE during LoginController tests
            if (testComponent.userService() != null) {
                Mockito.lenient()
                    .when(testComponent.userService().setStatus(
                        Mockito.any(de.uniks.stp25.settletp.model.User.class),
                        Mockito.any(de.uniks.stp25.settletp.model.enums.Status.class)))
                    .thenReturn(io.reactivex.rxjava3.core.Observable.just(dummyUser));
            }

            // Provide default stub for FriendsService.getFriends to avoid unfinished stubbing in
            // BurgerMenuComponentTest when a specific stub is later applied. If the FriendsService
            // instance is not a mock (should not happen after TestModule fix) this lenient call is
            // ignored.
            if (testComponent.friendsService() != null) {
                Mockito.lenient()
                    .when(testComponent.friendsService().getFriends(Mockito.anyString(), Mockito.anyString()))
                    .thenReturn(io.reactivex.rxjava3.core.Observable.just(java.util.List.of()));
            }
        } catch (Exception ignored) {
            // In case tokenProvider() returns null (should not happen), ignore.
        }

        app.setComponent(testComponent);
        app.start(stage);
        stage.requestFocus();
    }

    @BeforeEach
    public void showStage() throws Exception {
        FxToolkit.setupStage(Stage::show);
        waitForFxEvents();
    }

    @Override
    public void stop() throws Exception {
        super.stop();
        app.stop();
        this.app = null;
        this.stage = null;
        this.testComponent = null;
    }

    @AfterAll
    public static void afterAll() {
        Mockito.framework().clearInlineMocks();
    }
}
