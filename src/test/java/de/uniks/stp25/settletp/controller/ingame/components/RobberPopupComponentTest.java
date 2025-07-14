package de.uniks.stp25.settletp.controller.ingame.components;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.services.*;
import de.uniks.stp25.settletp.util.*;
import java.lang.reflect.*;
import java.util.*;
import javafx.application.*;
import javafx.embed.swing.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import org.junit.jupiter.api.*;
import org.mockito.*;

class RobberPopupComponentTest {

    /* --------------------------------------------------------------------- */
    /* JavaFX bootstrap – executed once for this test class                  */
    /* --------------------------------------------------------------------- */
    private static volatile boolean fxStarted;

    @BeforeAll
    static void startFx() {
        if (!fxStarted) {
            new JFXPanel();                 // starts JavaFX toolkit
            Platform.setImplicitExit(false);
            fxStarted = true;
        }
    }

    /* --------------------------------------------------------------------- */
    @Test
    void renderAndRandomButton() throws Exception {
        ActiveGameCache cache = mock(ActiveGameCache.class);
        ActiveGameService svc = mock(ActiveGameService.class);

        // --- prepare observable map ------------------------------------------------
        User u = new User("7", "TargetUser", "", "0", "0", null);
        javafx.collections.ObservableMap<String, User> users =
            javafx.collections.FXCollections.observableHashMap();
        users.put("7", u);
        when(cache.getUsers()).thenReturn(users);
        when(cache.getLastRob()).thenReturn(new Point3D(0, 0, 0));

        try (MockedStatic<AvatarCache> avatar = Mockito.mockStatic(AvatarCache.class)) {
            avatar.when(() -> AvatarCache.get(any(), anyInt(), anyInt()))
                .thenReturn(new javafx.scene.image.WritableImage(64, 64));

            // --- create component ---------------------------------------------------
            Player p = new Player("g1", "7", "00000", true,
                0, null, null, 0, 0, null, null, 0);

            RobberPopupComponent comp = new RobberPopupComponent();
            comp.activeGameCache = cache;
            comp.activeGameService = svc;
            comp.players = List.of(p);

            runOnFxAndWait(comp::render);

            // access private FXML field playerBox
            Field boxF = RobberPopupComponent.class.getDeclaredField("playerBox");
            boxF.setAccessible(true);
            HBox box = (HBox) boxF.get(comp);
            Assertions.assertEquals(1, box.getChildren().size(),
                "Exactly one player entry should be rendered");

            // click random button, not any, but the one XD
            Field rndF = RobberPopupComponent.class.getDeclaredField("randomButton");
            rndF.setAccessible(true);
            Button random = (Button) rndF.get(comp);

            runOnFxAndWait(random::fire);

            verify(svc).robPlayer(anyString(), eq(0), eq(0), eq(0));
        }
    }

    /* --------------------------------------------------------------------- */
    private static void runOnFxAndWait(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
            return;
        }
        java.util.concurrent.CountDownLatch latch = new java.util.concurrent.CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } finally {
                latch.countDown();
            }
        });
        try {
            latch.await();
        } catch (InterruptedException ignored) {
        }
    }

}