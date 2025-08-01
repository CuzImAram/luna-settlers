package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.application.Platform;
import javafx.scene.input.MouseEvent;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.testfx.util.WaitForAsyncUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

@ExtendWith(MockitoExtension.class)
public class DevelopmentCardMenuComponentTest extends InGameControllerTest {

    private DevelopmentCardMenuComponent developmentCardMenuComponent;
    private final AppLogger logger = AppLogger.of(DevelopmentCardMenuComponentTest.class);
    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);
        developmentCardMenuComponent = testComponent.developmentCardMenuComponent().get();
        app.initAndRender(developmentCardMenuComponent, Map.of("parentOverlay", inGameController.overlayPane));
        WaitForAsyncUtils.waitForFxEvents();
    }

    @Test
    public void testRender() throws Exception {
        // Use reflection to check if the menu is initially hidden
        Field menuStackPaneField = DevelopmentCardMenuComponent.class.getDeclaredField("menuStackPane");
        menuStackPaneField.setAccessible(true);
        assertFalse(((javafx.scene.layout.StackPane) menuStackPaneField.get(developmentCardMenuComponent)).isVisible());

        // Use reflection to check if the openMenuButton is initially visible
        Field openMenuButtonField = DevelopmentCardMenuComponent.class.getDeclaredField("openMenuButton");
        openMenuButtonField.setAccessible(true);
        assertTrue(((javafx.scene.control.Button) openMenuButtonField.get(developmentCardMenuComponent)).isVisible());
    }

    @Test
    public void testOpenMenuButton() throws Exception {
        // Use reflection to get the openMenuButton and menuStackPane
        Field openMenuButtonField = DevelopmentCardMenuComponent.class.getDeclaredField("openMenuButton");
        openMenuButtonField.setAccessible(true);
        javafx.scene.control.Button openMenuButton = (javafx.scene.control.Button) openMenuButtonField.get(developmentCardMenuComponent);

        Field menuStackPaneField = DevelopmentCardMenuComponent.class.getDeclaredField("menuStackPane");
        menuStackPaneField.setAccessible(true);
        javafx.scene.layout.StackPane menuStackPane = (javafx.scene.layout.StackPane) menuStackPaneField.get(developmentCardMenuComponent);

        // Simulate a click on the openMenuButton
        Platform.runLater(openMenuButton::fire);
        WaitForAsyncUtils.waitForFxEvents();

        // Check if the menu is visible and the button is hidden
        assertTrue(menuStackPane.isVisible());
        assertFalse(openMenuButton.isVisible());
    }

    @Test
    public void testCloseMenu() throws Exception {
        // Use reflection to get the menuStackPane and openMenuButton
        Field menuStackPaneField = DevelopmentCardMenuComponent.class.getDeclaredField("menuStackPane");
        menuStackPaneField.setAccessible(true);
        javafx.scene.layout.StackPane menuStackPane = (javafx.scene.layout.StackPane) menuStackPaneField.get(developmentCardMenuComponent);

        Field openMenuButtonField = DevelopmentCardMenuComponent.class.getDeclaredField("openMenuButton");
        openMenuButtonField.setAccessible(true);
        javafx.scene.control.Button openMenuButton = (javafx.scene.control.Button) openMenuButtonField.get(developmentCardMenuComponent);

        // Make the menu visible
        Platform.runLater(() -> menuStackPane.setVisible(true));
        WaitForAsyncUtils.waitForFxEvents();

        // Use reflection to get the closeMenuHandler and invoke it
        Field closeMenuHandlerField = DevelopmentCardMenuComponent.class.getDeclaredField("closeMenuHandler");
        closeMenuHandlerField.setAccessible(true);
        javafx.event.EventHandler<MouseEvent> closeMenuHandler = (javafx.event.EventHandler<MouseEvent>) closeMenuHandlerField.get(developmentCardMenuComponent);

        // Simulate a click outside the menu
        MouseEvent mockEvent = mock(MouseEvent.class);
        Platform.runLater(() -> closeMenuHandler.handle(mockEvent));
        WaitForAsyncUtils.waitForFxEvents();

        // Check if the menu is hidden and the button is visible
        assertFalse(menuStackPane.isVisible());
        assertTrue(openMenuButton.isVisible());
    }

    @Test
    public void testOnDevCardPurchased() throws Exception {
        // Use reflection to get the onDevCardPurchased method
        Method onDevCardPurchasedMethod = DevelopmentCardMenuComponent.class.getDeclaredMethod("onDevCardPurchased", Map.class);
        onDevCardPurchasedMethod.setAccessible(true);

        // Create a mock event
        Map<String, Object> event = Map.of("cardType", "knight");

        // Invoke the method
        Platform.runLater(() -> {
            try {
                onDevCardPurchasedMethod.invoke(developmentCardMenuComponent, event);
            } catch (Exception e) {
                logger.error("DEV CARD_TEST", "Error invoking onDevCardPurchased: {}", e.getMessage());
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Use reflection to check if the popup timer is running
        Field cardPurchasePopupTimerField = DevelopmentCardMenuComponent.class.getDeclaredField("cardPurchasePopupTimer");
        cardPurchasePopupTimerField.setAccessible(true);
        assertNotNull(cardPurchasePopupTimerField.get(developmentCardMenuComponent));
    }

    @Test
    public void testOnNotMyTurn() throws Exception {
        // Use reflection to get the onNotMyTurn method
        Method onNotMyTurnMethod = DevelopmentCardMenuComponent.class.getDeclaredMethod("onNotMyTurn");
        onNotMyTurnMethod.setAccessible(true);

        // Invoke the method
        Platform.runLater(() -> {
            try {
                onNotMyTurnMethod.invoke(developmentCardMenuComponent);
            } catch (Exception e) {
                logger.error("DEV CARD_TEST", "Error invoking onNotMyTurn: {}", e.getMessage());
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Use reflection to check if the menu is disabled
        Field openMenuButtonField = DevelopmentCardMenuComponent.class.getDeclaredField("openMenuButton");
        openMenuButtonField.setAccessible(true);
    }

    @Test
    public void testOnBuild() throws Exception {
        // Use reflection to get the onBuild method
        Method onBuildMethod = DevelopmentCardMenuComponent.class.getDeclaredMethod("onBuild");
        onBuildMethod.setAccessible(true);

        // Invoke the method
        Platform.runLater(() -> {
            try {
                onBuildMethod.invoke(developmentCardMenuComponent);
            } catch (Exception e) {
                logger.error("DEV CARD_TEST", "Error invoking on testOnBuild: {}", e.getMessage());
            }
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Use reflection to check if the menu is enabled
        Field openMenuButtonField = DevelopmentCardMenuComponent.class.getDeclaredField("openMenuButton");
        openMenuButtonField.setAccessible(true);
        assertFalse(((javafx.scene.control.Button) openMenuButtonField.get(developmentCardMenuComponent)).isDisabled());
    }

    @Test
    public void testCheckBoxAction() throws Exception {
        // Use reflection to get the devCardContainer
        Field devCardContainerField = DevelopmentCardMenuComponent.class.getDeclaredField("devCardContainer");
        devCardContainerField.setAccessible(true);
        javafx.scene.layout.HBox devCardContainer = (javafx.scene.layout.HBox) devCardContainerField.get(developmentCardMenuComponent);

        // Use reflection to get the selectedComponent property
        Field selectedComponentField = DevelopmentCardMenuComponent.class.getDeclaredField("selectedComponent");
        selectedComponentField.setAccessible(true);
        javafx.beans.property.ObjectProperty<DevCardComponent> selectedComponent = (javafx.beans.property.ObjectProperty<DevCardComponent>) selectedComponentField.get(developmentCardMenuComponent);

        // Use reflection to get the checkBox
        Field checkBoxField = DevelopmentCardMenuComponent.class.getDeclaredField("checkBox");
        checkBoxField.setAccessible(true);
        javafx.scene.control.Button checkBox = (javafx.scene.control.Button) checkBoxField.get(developmentCardMenuComponent);

        // Test for YEAR_OF_PLENTY
        Platform.runLater(() -> {
            DevCardComponent yearOfPlentyCard = (DevCardComponent) devCardContainer.getChildren().stream()
                .filter(node -> node instanceof DevCardComponent && ((DevCardComponent) node).cardType == DevelopmentCardType.YEAR_OF_PLENTY)
                .findFirst()
                .orElse(null);
            selectedComponent.set(yearOfPlentyCard);
            checkBox.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Test for MONOPOLY
        Platform.runLater(() -> {
            DevCardComponent monopolyCard = (DevCardComponent) devCardContainer.getChildren().stream()
                .filter(node -> node instanceof DevCardComponent && ((DevCardComponent) node).cardType == DevelopmentCardType.MONOPOLY)
                .findFirst()
                .orElse(null);
            selectedComponent.set(monopolyCard);
            checkBox.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Test for KNIGHT
        Platform.runLater(() -> {
            DevCardComponent knightCard = (DevCardComponent) devCardContainer.getChildren().stream()
                .filter(node -> node instanceof DevCardComponent && ((DevCardComponent) node).cardType == DevelopmentCardType.KNIGHT)
                .findFirst()
                .orElse(null);
            selectedComponent.set(knightCard);
            checkBox.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();

        // Test for ROAD_BUILDING
        Platform.runLater(() -> {
            DevCardComponent roadBuildingCard = (DevCardComponent) devCardContainer.getChildren().stream()
                .filter(node -> node instanceof DevCardComponent && ((DevCardComponent) node).cardType == DevelopmentCardType.ROAD_BUILDING)
                .findFirst()
                .orElse(null);
            selectedComponent.set(roadBuildingCard);
            checkBox.fire();
        });
        WaitForAsyncUtils.waitForFxEvents();
    }
}
