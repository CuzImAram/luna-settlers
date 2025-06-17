package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static de.uniks.stp25.settletp.controller.TestConstants.PLAYER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.network.Event;
import io.reactivex.rxjava3.subjects.BehaviorSubject;
import io.reactivex.rxjava3.subjects.Subject;
import java.util.Map;
import java.util.function.Predicate;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

public class PlayerCardComponentTest extends ControllerTest {

    protected PlayerComponent playerComponent;

    public Subject<Event<Player>> playerSubject = BehaviorSubject.create();

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);

        javafx.scene.layout.StackPane root = new javafx.scene.layout.StackPane();
        javafx.scene.Scene scene = new javafx.scene.Scene(root, 800, 600);
        stage.setScene(scene);
        stage.show();

        playerComponent = testComponent.inGameController().get().playerComponentProvider.get();
        playerComponent.activeGameCache = new ActiveGameCache();

        // stub current user
        doReturn(OWN_USER).when(testComponent.tokenProvider()).getCurrentUser();

        doReturn(playerSubject)
            .when(testComponent.webSocketBus())
            .playerEvents(any(Predicate.class));

        app.show(playerComponent, Map.of("player", PLAYER, "user", OWN_USER));
    }

    @Test
    public void initialRenderTest() {
        assertEquals("3", playerComponent.resourceCountLabel.getText());
        assertEquals("own user", playerComponent.playerNameLabel.getText());
        assertNotNull(playerComponent.playerAvatarImage.getImage());
    }
}
