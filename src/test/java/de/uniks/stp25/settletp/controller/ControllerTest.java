package de.uniks.stp25.settletp.controller;

import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import dagger.internal.Provider;
import de.uniks.stp25.settletp.App;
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
