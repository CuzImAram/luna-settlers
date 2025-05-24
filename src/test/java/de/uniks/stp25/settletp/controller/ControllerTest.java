package de.uniks.stp25.settletp.controller;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.dagger.DaggerTestComponent;
import de.uniks.stp25.settletp.dagger.TestComponent;
import javafx.stage.Stage;
import javax.inject.Provider;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;
import org.mockito.Spy;
import org.testfx.api.FxToolkit;
import org.testfx.framework.junit5.ApplicationTest;

public class ControllerTest extends ApplicationTest {

    @Spy
    protected App app = new App();


    protected Stage stage;
    public TestComponent testComponent;

    protected static <T> Provider<T> spyProvider(Provider<T> base) {
        return new Provider<T>() {
            @Override
            public T get() {
                return base.get();
            }
        };
    }

    @Override
    public void init() throws Exception {
        FxToolkit.registerStage(Stage::new);
    }

    @BeforeAll
    public static void configureTestFx() {
        System.setProperty("testfx.robot.minWait", "0");     // keine minimale Pause
        System.setProperty("testfx.robot.sleep", "0");       // kein extra Sleep
        //System.setProperty("testfx.headless", "true");       // wenn Du Headless laufen willst
        // und Animationen global ausschalten
    }

    @BeforeEach
    public void initMocks() {
        MockitoAnnotations.openMocks(this);
        // wait for UI components to load
        try {
            Thread.sleep(300);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        this.stage = stage;
        stage.setX(0);
        stage.setY(0);
        testComponent = (TestComponent) DaggerTestComponent
            .builder()
            .mainApp(app)
            .build();
        app.setComponent(testComponent);
        app.start(stage);
        stage.requestFocus();


    }

    @Override
    public void stop() throws Exception {
        super.stop();
        app.stop();
        app = null;
        stage = null;
        testComponent = null;
    }

    @AfterAll
    public static void cleanup() {
        // cleanup mockito
        Mockito.framework().clearInlineMocks();
    }
}
