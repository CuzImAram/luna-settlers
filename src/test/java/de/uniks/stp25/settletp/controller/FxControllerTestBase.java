package de.uniks.stp25.settletp.controller;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.dagger.DaggerTestComponent;
import de.uniks.stp25.settletp.di.components.MainComponent;
import de.uniks.stp25.settletp.network.repositories.AuthRepository;
import de.uniks.stp25.settletp.network.websocket.WebSocketClient;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import io.reactivex.rxjava3.subjects.PublishSubject;
import de.uniks.stp25.settletp.model.LoginResult;
import javafx.stage.Stage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.testfx.api.FxToolkit;
import org.testfx.framework.junit5.ApplicationExtension;
import static org.mockito.Mockito.*;

/**
 * Base class for JavaFX controller tests. Sets up the Application lifecycle via TestFX's ApplicationExtension.
 * Stubs out repositories and WebSocket client with Subjects for fine-grained control in tests.
 * Cleans up JavaFX after each test to avoid side effects.
 */
@ExtendWith(ApplicationExtension.class)
public abstract class FxControllerTestBase {

    protected App app;
    protected Stage stage;
    protected MainComponent component;

    protected AuthRepository authRepository;
    protected TokenProvider tokenProvider;
    protected WebSocketClient webSocketClient;

    // Subjects to push events in test methods
    protected PublishSubject<LoginResult> authSubject;
    protected PublishSubject<Object> wsSubject;

    @BeforeEach
    public void setUp(Stage stage) throws Exception {
        this.stage = stage;
        // initialize application
        app = new App();

        // create Subjects for stubbing async streams
        authSubject = PublishSubject.<LoginResult>create();
        wsSubject = PublishSubject.create();

        // stub dependencies
        authRepository = mock(AuthRepository.class);
        when(authRepository.login(any())).thenReturn(authSubject);

        tokenProvider = mock(TokenProvider.class);
        when(tokenProvider.getAccessToken()).thenReturn("");

        webSocketClient = mock(WebSocketClient.class);
        when(webSocketClient.listen(anyString(), any()))
            .thenAnswer(inv -> wsSubject.ofType(inv.getArgument(1)));

        // build Dagger component (tests should configure TestModule to provide above mocks)
        component = DaggerTestComponent
            .builder()
            .mainApp(app)
            .build();
        app.setComponent(component);

        // start application
        app.start(stage);
    }

    @AfterEach
    public void tearDown() throws Exception {
        FxToolkit.cleanupStages();
        FxToolkit.cleanupApplication(app);
    }
}