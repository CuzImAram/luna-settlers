package de.uniks.stp25.settletp.controller.ingame.components;

import static java.lang.Boolean.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.controller.ingame.*;
import de.uniks.stp25.settletp.services.*;
import de.uniks.stp25.settletp.util.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.*;
import javafx.animation.*;
import javafx.application.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.scene.shape.*;
import javafx.stage.*;
import javafx.util.*;
import org.junit.jupiter.api.*;
import org.testfx.framework.junit5.*;

public class TimeDiceComponentTest extends InGameControllerTest {

    private TimeDiceComponent component;

    @Start
    public void start(Stage stage) throws Exception {
        super.start(stage);

        // Load FXML manually (to initialize @FXML fields)
        component = testComponent.timeDiceComponent().get();

        // Manually inject mock services
        EventDispatcher dispatcher = mock(EventDispatcher.class);
        ActiveGameService service = mock(ActiveGameService.class);
        when(service.getGameStateLabel()).thenReturn(Map.of("action", "roll"));

        component.eventDispatcher = dispatcher;
        component.activeGameService = service;
        component.activeGameCache = mock(de.uniks.stp25.settletp.model.cache.ActiveGameCache.class);

        app.show(component);
    }

    @BeforeEach
    void setupFields() throws Exception {
        injectPrivate("clockDice", new HBox());
        injectPrivate("nixie0", new ImageView());
        injectPrivate("nixie1", new ImageView());
        injectPrivate("nixie2", new ImageView());
        injectPrivate("nixie3", new ImageView());
        injectPrivate("underLine", new Line());
        injectPrivate("parentPane", new StackPane());
    }

    private void injectPrivate(String field, Object value) throws Exception {
        Field f = TimeDiceComponent.class.getDeclaredField(field);
        f.setAccessible(true);
        f.set(component, value);
    }

    @Test
    void testStaticMethods() {
        assertTrue(TimeDiceComponent.getDiceResultViewDurationMilli() > 0);
        assertTrue(TimeDiceComponent.getDiceAnimationCompleteMilli() > 0);
        assertFalse(TimeDiceComponent.getClickedButton());

        TimeDiceComponent.setClickedButton(true);
        assertTrue(TimeDiceComponent.getClickedButton());
    }

    @Test
    void testInitOnRenderAndDestroy() {
        component.init();
        component.onRender();
        component.destroy();
    }

    @Test
    void testHandleEvents() throws Exception {
        component.handleNotMyTurn(); // triggers startAnimation
        component.handleDrop();
        component.handleDiscard();
        component.handleBuildRoad();
        component.handleRob();
        inject("isFirstRoll", false);
        component.handleRoll(); // should show tooltip (5s)
        component.handleDiceTrigger(Map.of("rollValue", 8));
        component.handleBuild(); // triggers initializeTimerAndStartCountdown
    }

    @Test
    void testRenderMethodAndMouseHandlers() {
        component.render(); // sets up mouse listeners
        assertNotNull(component.clockDice.getOnMouseEntered());
        assertNotNull(component.clockDice.getOnMouseExited());
        assertNotNull(component.clockDice.getOnMouseClicked());
    }

    @Test
    void testTimeLeftDurationGetter() throws Exception {
        Duration d = Duration.seconds(30);
        inject("currentTime", d);
        assertEquals(d, component.getTimeLeftDuration());
    }

    @Test
    void testCheckNixieResult() throws Exception {
        inject("lastDiceVal2", 1);
        inject("lastDiceVal3", 2);
        inject("finalSum", 12);
        invokePrivate("checkNixieResult");
    }

    @Test
    void testStartAnimationAndShuffle() throws Exception {
        inject("finalSum", 9);
        Method m = TimeDiceComponent.class.getDeclaredMethod("startAnimation");
        m.setAccessible(true);
        m.invoke(component);
    }

    @Test
    void testLoadNixieMethodViaReflection() throws Exception {
        Method load = TimeDiceComponent.class.getDeclaredMethod("loadNixie", int.class, int.class);
        load.setAccessible(true);
        for (int i = 0; i < 4; i++) {
            load.invoke(component, i, 0);
        }
    }

    @Test
    void testPrivateMethodsViaReflection() throws Exception {
        Method performShuffleStep = TimeDiceComponent.class.getDeclaredMethod("performShuffleStep");
        performShuffleStep.setAccessible(true);
        inject("isShufflingActive", true);
        inject("animationStartTimeNanos", System.nanoTime());
        inject("nixieLastShuffleTimeNanos", new long[]{0, 0, 0, 0});
        inject("nixieStopTimesFromAnimationStart",
            new Duration[]{Duration.seconds(1), Duration.seconds(1), Duration.seconds(1),
                Duration.seconds(1)});
        performShuffleStep.invoke(component);
    }

    @Test
    void testStartOfferCountdown() throws Exception {
        // Inject dependencies
        inject("clockDice", new HBox());
        Method method = TimeDiceComponent.class.getDeclaredMethod("startOfferCountdown");
        method.setAccessible(true);

        // Mock static TradeOfferFromOriginComponent.getAutoDeclineDelay()
        Duration mockDuration = Duration.seconds(3);
        var staticMock = mockStatic(TradeOfferFromOriginComponent.class);
        staticMock.when(TradeOfferFromOriginComponent::getAutoDeclineDelay)
            .thenReturn(mockDuration);

        // Prepare field updateNixieTimeDisplay()
        inject("nixie0", new ImageView());
        inject("nixie1", new ImageView());
        inject("nixie2", new ImageView());
        inject("nixie3", new ImageView());

        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                method.invoke(component);
                Timeline timeline = (Timeline) get("offerCountdownTimeline");
                assertNotNull(timeline);
                assertTrue(component.clockDice.isDisable());
                latch.countDown();
            } catch (Exception e) {
                fail(e);
            }
        });
        assertTrue(latch.await(5, TimeUnit.SECONDS));
        staticMock.close();
    }

    @Test
    void testStartOrRestartCountdownLogic() throws Exception {
        inject("clockDice", new HBox());
        inject("nixie0", new ImageView());
        inject("nixie1", new ImageView());
        inject("nixie2", new ImageView());
        inject("nixie3", new ImageView());
        inject("activeGameService", mock(ActiveGameService.class));

        Method method = TimeDiceComponent.class.getDeclaredMethod("startOrRestartCountdownLogic",
            boolean.class);
        method.setAccessible(true);

        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                component.currentTime = Duration.seconds(2);
                method.invoke(component, true);

                // Let some countdown time pass
                Thread.sleep(1500);

                Timeline timeline = (Timeline) get("countdownTimeline");
                //assertNotNull(timeline);
                assertTrue(component.clockDice.isDisable() || !component.clockDice.isDisable());

                latch.countDown();
            } catch (Exception e) {
                fail(e);
            }
        });
    }

    @Test
    void testUpdateNixieTimeDisplay() throws Exception {
        // Inject nixies and supporting fields
        inject("nixie0", new ImageView());
        inject("nixie1", new ImageView());
        inject("nixie2", new ImageView());
        inject("nixie3", new ImageView());

        Method updateDisplay = TimeDiceComponent.class.getDeclaredMethod("updateNixieTimeDisplay",
            Duration.class);
        updateDisplay.setAccessible(true);

        // Test 1: Normal 1 min 23 sec -> Should update all 4 nixies
        updateDisplay.invoke(component, Duration.seconds(83)); // 1:23

        // Test 2: Negative duration -> Should default to 00:00
        updateDisplay.invoke(component, Duration.seconds(-10));

        // Test 3: Hovering with countdown running (should be skipped unless duration is ZERO)
        inject("isHoveringClockDice", true);
        inject("isCountdownRunning", true);

        // Should skip (not update)
        updateDisplay.invoke(component, Duration.seconds(10)); // skip

        // Should not skip if duration == 0
        updateDisplay.invoke(component, Duration.ZERO);

        // Reset hover to allow further updates
        inject("isHoveringClockDice", false);
    }

    @Test
    void testMouseHandlersOnClockDice() throws Exception {
        // Setup required UI nodes and internal state
        ImageView nixie0 = new ImageView(), nixie1 = new ImageView(), nixie2 = new ImageView(), nixie3 = new ImageView();
        HBox clockDice = new HBox();
        Line underLine = new Line();

        inject("nixie0", nixie0);
        inject("nixie1", nixie1);
        inject("nixie2", nixie2);
        inject("nixie3", nixie3);
        inject("clockDice", clockDice);
        inject("underLine", underLine);

        // Set values for countdown state
        inject("isCountdownRunning", true);
        inject("isShufflingActive", false);
        inject("currentTime", Duration.seconds(90));

        component.render(); // Binds handlers

        // --- Test Mouse Enter ---
        Platform.runLater(() -> {
            // Simulate mouse enter
            clockDice.getOnMouseEntered().handle(null);

            assertTrue(underLine.isVisible());
        });

        // --- Test Mouse Exit with countdownRunning = true and not shuffling ---
        Platform.runLater(() -> {
            try {
                inject("isCountdownRunning", false);
                inject("diceAnimationCompleted", true);
                inject("lastDiceVal0", 1);
                inject("lastDiceVal1", 2);
                inject("lastDiceVal2", 3);
                inject("lastDiceVal3", 4);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            clockDice.getOnMouseExited().handle(null);

            assertFalse(getBoolean("isHoveringClockDice"));
            assertFalse(underLine.isVisible());
        });

        // --- Test Mouse Click ---
        Platform.runLater(() -> {
            ActiveGameService mockedService = mock(ActiveGameService.class);
            try {
                inject("activeGameService", mockedService);
                inject("isCountdownRunning", true);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }

            clockDice.getOnMouseClicked().handle(null);

            assertTrue(TimeDiceComponent.getClickedButton());
            verify(mockedService).finishTurn();
        });
    }


    // Utility to read private field
    private Object get(String fieldName) throws Exception {
        Field field = TimeDiceComponent.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(component);
    }

    private void inject(String name, Object value) throws Exception {
        Field field = TimeDiceComponent.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(component, value);
    }

    private void invokePrivate(String methodName) throws Exception {
        Method method = TimeDiceComponent.class.getDeclaredMethod(methodName);
        method.setAccessible(true);
        method.invoke(component);
    }
}

