package de.uniks.stp25.settletp.controller.ingame.components;

import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import javafx.application.Platform;
import javafx.embed.swing.JFXPanel;
import javafx.event.EventHandler;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * RoadComponent UI-independent logic tests. Only core state changes and event handler wiring are
 * verified – no rendering assertions are performed.
 */
class RoadComponentTest {

    @BeforeAll
    static void initFx() {
        new JFXPanel(); // headless JavaFX init
    }

    @Test
    void previewEnablesAndDisablesCorrectly() throws Exception {
        RoadComponent rc = new RoadComponent();

        // Initially neither road nor preview is visible
        assertTrue(rc.isEmpty());
        assertFalse(rc.isInPreview());

        // Activate preview
        Platform.runLater(() -> rc.showPreview(Color.AQUA));
        waitFx();
        assertTrue(rc.isInPreview(), "Preview flag should be true after showPreview()");

        // Disable preview again
        Platform.runLater(rc::disablePreview);
        waitFx();
        assertFalse(rc.isInPreview(), "Preview must be disabled afterwards");
    }

    @Test
    void interactionHandlerIsInvokedOnClick() throws Exception {
        RoadComponent rc = new RoadComponent();
        rc.showEmptyHitbox(); // ensure hitbox exists

        CountDownLatch latch1 = new CountDownLatch(1);
        EventHandler<MouseEvent> handler = e -> latch1.countDown();

        Platform.runLater(() -> rc.enableInteraction(handler));
        waitFx();

        // Fire synthetic mouse click on hitboxLine (which is the top child)
        Platform.runLater(() -> {
            MouseEvent evt = new MouseEvent(MouseEvent.MOUSE_CLICKED,
                0, 0, 0, 0, MouseButton.PRIMARY, 1,
                false, false, false, false,
                true, false, false, true, false, false, null);
            rc.getChildren().get(1).fireEvent(evt); // hitboxLine is second child
        });

        assertTrue(latch1.await(1, TimeUnit.SECONDS), "Interaction handler not executed");

        // After disableInteraction clicks must be ignored
        CountDownLatch latch2 = new CountDownLatch(1);
        Platform.runLater(rc::disableInteraction);
        waitFx();
        Platform.runLater(() -> {
            MouseEvent evt = new MouseEvent(MouseEvent.MOUSE_CLICKED,
                0, 0, 0, 0, MouseButton.PRIMARY, 1,
                false, false, false, false,
                true, false, false, true, false, false, null);
            rc.getChildren().get(1).fireEvent(evt);
        });
        assertFalse(latch2.await(300, TimeUnit.MILLISECONDS), "Handler should not run after disable");
    }

    private static void waitFx() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(latch::countDown);
        latch.await(1, TimeUnit.SECONDS);
    }
}
