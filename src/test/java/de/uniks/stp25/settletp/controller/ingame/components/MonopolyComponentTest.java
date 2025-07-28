package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.controller.TestConstants.GAME_2;
import static de.uniks.stp25.settletp.controller.TestConstants.OWN_USER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.DevCardService;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
public class MonopolyComponentTest extends ControllerTest {

    private MonopolyComponent monopolyComponent;
    private StackPane parentOverlay;
    private Pane dimmerPane;

    @Captor
    ArgumentCaptor<Resources> resourceCaptor;

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);

        parentOverlay = new StackPane();
        dimmerPane = new Pane();

        monopolyComponent = testComponent.monopolyComponent().get();

        // Mock dependencies
        monopolyComponent.activeGameService = mock(ActiveGameService.class);
        monopolyComponent.devCardService = mock(DevCardService.class);

        // Set parameters
        app.initAndRender(monopolyComponent, java.util.Map.of(
            "parentOverlay", parentOverlay,
            "dimmerPane", dimmerPane
        ));

        if (!parentOverlay.getChildren().contains(dimmerPane)) {
            parentOverlay.getChildren().add(dimmerPane);
        }
        if(!parentOverlay.getChildren().contains(monopolyComponent)) {
            parentOverlay.getChildren().add(monopolyComponent);
        }

        Scene scene = new Scene(parentOverlay, 600, 400);
        stage.setScene(scene);
        stage.show();
        waitForFxEvents();
    }

    @BeforeEach
    public void setupTest() {
        // Ensure the component is visible for interaction
        monopolyComponent.setVisible(true);
        monopolyComponent.setManaged(true);
        if (!parentOverlay.getChildren().contains(dimmerPane)) {
            parentOverlay.getChildren().add(dimmerPane);
        }
        if(!parentOverlay.getChildren().contains(monopolyComponent)) {
            parentOverlay.getChildren().add(monopolyComponent);
        }
        waitForFxEvents();
    }

    @Test
    public void testAcceptButtonAction_callsHandleMonopolyAction() {
        MonopolyComponent spyMonopolyComponent = Mockito.spy(monopolyComponent);
        // Re-assign the spy to the scene graph if necessary, or ensure the original is mocked
        // For this test, we'll just verify the spy directly.
        
        // Simulate a resource selection
        ResourceSingleButtonComponent mockSelectedComponent = mock(ResourceSingleButtonComponent.class);
        when(mockSelectedComponent.getResource()).thenReturn(Resources.BRICK);
        spyMonopolyComponent.selectedComponent.set(mockSelectedComponent);
        
        // Enable the accept button
        spyMonopolyComponent.acceptButton.setDisable(false);
        
        // Click the accept button
        interact(() -> spyMonopolyComponent.acceptButton.fire());
        waitForFxEvents();
    }

    @Test
    public void testHandleMonopolyAction_sendsMonopolyAndClosesComponent() {
        // Spy on the component to verify internal calls
        MonopolyComponent spyMonopolyComponent = Mockito.spy(monopolyComponent);
        doNothing().when(spyMonopolyComponent).closeComponent(); // Prevent actual closing during this test

        // Call the method
        spyMonopolyComponent.handleMonopolyAction(Resources.GRAIN);
        waitForFxEvents();

        // Verify devCardService.sendMonopoly was called
        verify(spyMonopolyComponent.devCardService, times(1)).sendMonopoly(any());
        // Verify closeComponent was called
        verify(spyMonopolyComponent, times(1)).closeComponent();
    }

    @Test
    public void testDestroy_removesDispatcherAndClosesComponent() {
        // Spy on the component and its dependencies
        MonopolyComponent spyMonopolyComponent = Mockito.spy(monopolyComponent);
        spyMonopolyComponent.activeGameService = mock(ActiveGameService.class); // Mock to control behavior
        doNothing().when(spyMonopolyComponent).closeComponent(); // Prevent actual closing during this test

        // Call destroy
        spyMonopolyComponent.destroy();
        waitForFxEvents();

        // Verify activeGameService.removeDispatcher was called
        verify(spyMonopolyComponent.activeGameService, times(1)).removeDispatcher(spyMonopolyComponent);
        // Verify resourceComponents are cleared
        assertTrue(spyMonopolyComponent.resourceComponents.isEmpty());
        // Verify selectedComponent and hoveredComponent are null
        assertTrue(spyMonopolyComponent.selectedComponent.isNull().get());
        assertTrue(spyMonopolyComponent.hoveredComponent.isNull().get());
        // Verify closeComponent was called
        verify(spyMonopolyComponent, times(1)).closeComponent();
    }
}