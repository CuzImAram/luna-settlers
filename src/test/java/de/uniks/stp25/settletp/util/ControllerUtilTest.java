package de.uniks.stp25.settletp.util;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.subjects.PublishSubject;
import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mockito;
import org.testfx.framework.junit5.ApplicationExtension;
import org.testfx.util.WaitForAsyncUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;

/**
 * A collection of focused tests that exercise the various static helper
 * functions inside {@link ControllerUtil}.  The class uses JavaFX components
 * and therefore runs on the JavaFX thread via the {@link ApplicationExtension}
 * provided by TestFX.
 */
@ExtendWith(ApplicationExtension.class)
public class ControllerUtilTest {

    private Stage stage;
    private PersistenceManager pm;

    @org.testfx.framework.junit5.Start
    private void start(Stage primaryStage) {
        this.stage = primaryStage;
        this.pm = new PersistenceManager();

        primaryStage.setScene(new Scene(new Pane(), 100, 100));
        primaryStage.show();
    }

    /* ---------------------------------------------------------------------
     * Full-screen handling
     * ------------------------------------------------------------------- */
    @Test
    void testFullscreenLocking() {
        // Lock full screen
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            ControllerUtil.setLockedFullscreen(true, stage, pm);
            latch.countDown();
        });
        await(latch);
        assertTrue(stage.isFullScreen());
        assertTrue(ControllerUtil.isFullscreenLocked(stage, pm));

        // Unlock again
        CountDownLatch latch2 = new CountDownLatch(1);
        Platform.runLater(() -> {
            ControllerUtil.setLockedFullscreen(false, stage, pm);
            latch2.countDown();
        });
        await(latch2);
        assertFalse(stage.isFullScreen());
        assertFalse(ControllerUtil.isFullscreenLocked(stage, pm));
    }

    /* ---------------------------------------------------------------------
     * Event subscription helper
     * ------------------------------------------------------------------- */
    @Test
    void testSubscribeEventDispatcher() {
        PublishSubject<Event<String>> subject = PublishSubject.create();

        List<String> received = new ArrayList<>();
        List<String> created = new ArrayList<>();
        List<String> updated = new ArrayList<>();
        List<String> deleted = new ArrayList<>();

        var disposable = ControllerUtil.subscribeEvent(subject,
            evt -> received.add(evt.data()),
            evt -> created.add(evt.data()),
            evt -> updated.add(evt.data()),
            evt -> deleted.add(evt.data()),
            throwable -> fail("Unexpected error: " + throwable)
        );

        subject.onNext(new Event<>("created", "A"));
        subject.onNext(new Event<>("updated", "B"));
        subject.onNext(new Event<>("deleted", "C"));
        subject.onNext(new Event<>("other", "ignored"));
        // null / incomplete events should simply be ignored and not crash
        // Events with null data should be ignored gracefully
        subject.onNext(new Event<>("created", null));

        WaitForAsyncUtils.waitForFxEvents();

        assertThat(received, contains("A", "B", "C", "ignored"));
        assertThat(created, contains("A"));
        assertThat(updated, contains("B"));
        assertThat(deleted, contains("C"));

        disposable.dispose();
    }

    /* ---------------------------------------------------------------------
     * ListView configuration helpers (both variants)
     * ------------------------------------------------------------------- */
    @Test
    void testConfigureListViewWithComparator() {
        ListView<Integer> listView = new ListView<>();
        ObservableList<Integer> data = FXCollections.observableArrayList();

        App mockApp = Mockito.mock(App.class, Mockito.CALLS_REAL_METHODS);

        // configure with custom comparator (descending order) and auto scroll
        Platform.runLater(() -> ControllerUtil.configureListView(
            mockApp,
            listView,
            data,
            d -> new Label(String.valueOf(d)),
            Comparator.<Integer>naturalOrder().reversed(),
            true));
        WaitForAsyncUtils.waitForFxEvents();

        // Add some data – duplicates different code paths inside updateItem
        Platform.runLater(() -> {
            data.addAll(1, 3, 2);
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Verify sorting happened (3,2,1)
        assertEquals(List.of(3, 2, 1), listView.getItems());
    }

    @Test
    void testConfigureListViewWithoutComparator() {
        ListView<String> listView = new ListView<>();
        ObservableList<String> data = FXCollections.observableArrayList();
        App mockApp = Mockito.mock(App.class, Mockito.CALLS_REAL_METHODS);

        Platform.runLater(() -> ControllerUtil.configureListView(
            mockApp,
            listView,
            data,
            Label::new,
            true));
        WaitForAsyncUtils.waitForFxEvents();

        Platform.runLater(() -> {
            data.add("first");
            data.add("second");
        });
        WaitForAsyncUtils.waitForFxEvents();

        assertEquals(2, listView.getItems().size());
    }

    /* ---------------------------------------------------------------------
     * Visual helper methods not dependent on a live UI
     * ------------------------------------------------------------------- */
    @Test
    void testTintImageAndCache() {
        WritableImage whitePixel = new WritableImage(1, 1);
        whitePixel.getPixelWriter().setColor(0, 0, Color.WHITE);

        Image tinted = ControllerUtil.tintImage(whitePixel, Color.RED);
        Color c = tinted.getPixelReader().getColor(0, 0);
        // Red should remain 1, green & blue should be multiplied by 0 -> 0
        assertEquals(1.0, c.getRed(), 1e-6);
        assertEquals(0.0, c.getGreen(), 1e-6);
        assertEquals(0.0, c.getBlue(), 1e-6);

        // The cache should serve the same instance for the same arguments
        Image tintedAgain = ControllerUtil.tintImage(whitePixel, Color.RED);
        assertSame(tinted, tintedAgain);
    }

    @Test
    void testUpdateResourceCountLabelAndDimmer() {
        Label l = new Label();

        ControllerUtil.updateResourceCountLabel(l, 5);
        assertEquals("5", l.getText());
        assertTrue(l.getStyle().contains("rgba(0, 255, 30, 1)"));

        ControllerUtil.updateResourceCountLabel(l, -2);
        assertEquals("2", l.getText());
        assertTrue(l.getStyle().contains("rgba(202, 16, 16, 1)"));

        ControllerUtil.updateResourceCountLabel(l, 0);
        assertEquals("0", l.getText());
        assertTrue(l.getStyle().contains("white"));

        ControllerUtil.dimmer(l);
        assertThat(l.getStyle(), containsString("rgba(0, 0, 0, 0.6)"));
    }

    /* ---------------------------------------------------------------------
     * Tooltip fade in / out helpers (exercise both code paths)
     * ------------------------------------------------------------------- */
    @Test
    void testFadeInAndOutTooltip() {
        Tooltip t = new Tooltip("hello");

        // Need an owner window to actually show the tooltip and create a Scene
        CountDownLatch showLatch = new CountDownLatch(1);
        Platform.runLater(() -> {
            t.show(stage, 10, 10);
            showLatch.countDown();
        });
        await(showLatch);

        // Now the tooltip owns a Scene/root – fadeInTooltip should operate on
        // those nodes. The call must not throw.
        ControllerUtil.fadeInTooltip(t);

        // Fade-out must execute the supplied callback eventually.
        CountDownLatch finished = new CountDownLatch(1);
        ControllerUtil.fadeOutTooltip(t, finished::countDown);
        await(finished);
    }

    /* ---------------------------------------------------------------------
     * Scroll to bottom helper – it only must not crash.
     * ------------------------------------------------------------------- */
    @Test
    void testScrollToBottomDoesNotThrow() {
        ListView<Integer> list = new ListView<>();
        list.getItems().addAll(1, 2, 3);

        Platform.runLater(() -> ControllerUtil.scrollToBottom(list));
        WaitForAsyncUtils.waitForFxEvents();
    }

    /* ---------------------------------------------------------------------
     * Small helper for blocking Platform.runLater calls
     * ------------------------------------------------------------------- */
    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(5, TimeUnit.SECONDS));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            fail("Interrupted while waiting for JavaFX Thread");
        }
    }
}
