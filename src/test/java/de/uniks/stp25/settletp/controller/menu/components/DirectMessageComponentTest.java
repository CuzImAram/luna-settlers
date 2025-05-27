package de.uniks.stp25.settletp.controller.menu.components;

import static de.uniks.stp25.settletp.controller.TestConstants.USER_2;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.uniks.stp25.settletp.controller.ControllerTest;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;

public class DirectMessageComponentTest extends ControllerTest {

    protected DirectMessageComponent directMessageComponent;

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        this.directMessageComponent = testComponent.directMessageComponent().get();

        this.directMessageComponent.chatPartner = USER_2;
        app.show(directMessageComponent);
    }

    @Test
    public void test() {
        assertTrue(true);
    }
}
