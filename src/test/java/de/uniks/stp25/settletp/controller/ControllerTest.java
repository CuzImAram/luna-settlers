package de.uniks.stp25.settletp.controller;

import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static org.mockito.ArgumentMatchers.any;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import dagger.internal.Provider;
import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import io.reactivex.rxjava3.core.Observable;
import javafx.stage.Stage;
import org.fulib.fx.controller.Subscriber;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;
import org.mockito.Spy;
import org.testfx.api.FxToolkit;
import org.testfx.framework.junit5.ApplicationTest;


public class ControllerTest extends ApplicationTest {

    @Spy
    public App app = new App();
    @Spy
    public final Subscriber subscriber = new Subscriber();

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
            Mockito.lenient().when(testComponent.tokenProvider().getCurrentUser())
                .thenReturn(OWN_USER);
            Mockito.lenient().when(testComponent.soundService().isMusicMuted())
                .thenReturn(false);
            Mockito.lenient().when(testComponent.soundService().isVFXMuted())
                .thenReturn(false);
            Mockito.lenient().when(testComponent.soundService().getMusicVolume())
                .thenReturn(0.6);
            Mockito.lenient().when(testComponent.soundService().getVFXVolume())
                .thenReturn(0.6);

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
        System.gc();
    }
}
