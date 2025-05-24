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


    @BeforeAll
    public static void configureTestFx() throws Exception {
        System.setProperty("testfx.robot.minWait", "0");
        System.setProperty("testfx.robot.sleep", "0");
        FxToolkit.registerPrimaryStage();
    }

    @BeforeEach
    public void initMocks() {
        MockitoAnnotations.openMocks(this);
    }

    @Override
    public void start(Stage stage) throws Exception {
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
        FxToolkit.cleanupStages();
        FxToolkit.cleanupApplication(app);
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
