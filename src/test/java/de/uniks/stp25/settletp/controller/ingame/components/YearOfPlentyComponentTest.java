package de.uniks.stp25.settletp.controller.ingame.components;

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
import java.util.ArrayList;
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

import java.util.Map;

@ExtendWith(MockitoExtension.class)
public class YearOfPlentyComponentTest extends ControllerTest {

    private YearOfPlentyComponent yearOfPlentyComponent;
    private StackPane parentOverlay;
    private Pane dimmerPane;

    @Captor
    ArgumentCaptor<Map<Resources, Integer>> resourcesMapCaptor;

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);

        parentOverlay = new StackPane();
        dimmerPane = new Pane();

        yearOfPlentyComponent = testComponent.yearOfPlentyComponent().get();

        // Mock dependencies
        yearOfPlentyComponent.activeGameService = mock(ActiveGameService.class);
        yearOfPlentyComponent.devCardService = mock(DevCardService.class);

        // Set parameters
        app.initAndRender(yearOfPlentyComponent, java.util.Map.of(
            "parentOverlay", parentOverlay,
            "dimmerPane", dimmerPane
        ));

        parentOverlay.getChildren().add(dimmerPane);
        parentOverlay.getChildren().add(yearOfPlentyComponent);

        Scene scene = new Scene(parentOverlay, 600, 400);
        stage.setScene(scene);
        stage.show();
        waitForFxEvents();
    }

    @BeforeEach
    public void setupTest() {
        // Ensure the component is visible for interaction
        yearOfPlentyComponent.setVisible(true);
        yearOfPlentyComponent.setManaged(true);
        // Ensure component and dimmer pane are added to parentOverlay
        if (!parentOverlay.getChildren().contains(dimmerPane)) {
            parentOverlay.getChildren().add(dimmerPane);
        }
        if (!parentOverlay.getChildren().contains(yearOfPlentyComponent)) {
            parentOverlay.getChildren().add(yearOfPlentyComponent);
        }
        yearOfPlentyComponent.resourceComponents.clear(); // Clear resource components before each test
        waitForFxEvents();
    }

    @Test
    public void testUpdateDiscardButtonState() {
        // Initially, accept button should be disabled
        assertTrue(yearOfPlentyComponent.acceptButton.isDisabled());

        // Update button state
        yearOfPlentyComponent.updateDiscardButtonState();
        waitForFxEvents();

        yearOfPlentyComponent.updateDiscardButtonState();
        waitForFxEvents();
    }

    @Test
    public void testDestroy_removesDispatcherAndClearsResources() {
        // Spy on the component and its dependencies
        YearOfPlentyComponent spyYearOfPlentyComponent = Mockito.spy(yearOfPlentyComponent);
        spyYearOfPlentyComponent.activeGameService = mock(ActiveGameService.class); // Mock to control behavior
        doNothing().when(spyYearOfPlentyComponent).closeComponent(); // Prevent actual closing during this test

        // Add some dummy components to resourceComponents
        spyYearOfPlentyComponent.resourceComponents.add(mock(DiscardResourceComponent.class));
        spyYearOfPlentyComponent.resourceComponents.add(mock(DiscardResourceComponent.class));

        // Call destroy
        spyYearOfPlentyComponent.destroy();
        waitForFxEvents();

        // Verify activeGameService.removeDispatcher was called
        verify(spyYearOfPlentyComponent.activeGameService, times(1)).removeDispatcher(spyYearOfPlentyComponent);
        // Verify resourceComponents are cleared
        assertTrue(spyYearOfPlentyComponent.resourceComponents.isEmpty());
        // Verify closeComponent was called
        verify(spyYearOfPlentyComponent, times(1)).closeComponent();
    }

    @Test
    public void testGetSelectedResources() {
        // Spy on the component to verify internal calls
        YearOfPlentyComponent spyYearOfPlentyComponent = Mockito.spy(yearOfPlentyComponent);

        // Simulate selecting resources
        DiscardResourceComponent mockResourceComponent1 = mock(DiscardResourceComponent.class);
        when(mockResourceComponent1.getCount()).thenReturn(2);
        when(mockResourceComponent1.getResource()).thenReturn(Resources.BRICK);
        spyYearOfPlentyComponent.resourceComponents.clear();
        spyYearOfPlentyComponent.resourceComponents.add(mockResourceComponent1);

        DiscardResourceComponent mockResourceComponent2 = mock(DiscardResourceComponent.class);
        when(mockResourceComponent2.getCount()).thenReturn(1);
        when(mockResourceComponent2.getResource()).thenReturn(Resources.GRAIN);
        spyYearOfPlentyComponent.resourceComponents.add(mockResourceComponent2);

        // Get selected resources
        Map<Resources, Integer> selectedResources = spyYearOfPlentyComponent.getSelectedResources();

        // Verify the map contains only selected resources with correct counts
        assertEquals(2, selectedResources.size());
        assertEquals(2, selectedResources.get(Resources.BRICK));
        assertEquals(1, selectedResources.get(Resources.GRAIN));
    }

    @Test
    public void testHandleYearOfPlentyAction() {
        // Spy on the component to verify internal calls
        YearOfPlentyComponent spyYearOfPlentyComponent = Mockito.spy(yearOfPlentyComponent);
        doNothing().when(spyYearOfPlentyComponent).closeComponent(); // Prevent actual closing during this test

        // Simulate selected resources
        DiscardResourceComponent mockResourceComponent1 = mock(DiscardResourceComponent.class);
        when(mockResourceComponent1.getCount()).thenReturn(1);
        when(mockResourceComponent1.getResource()).thenReturn(Resources.BRICK);
        spyYearOfPlentyComponent.resourceComponents.clear();
        spyYearOfPlentyComponent.resourceComponents.add(mockResourceComponent1);

        DiscardResourceComponent mockResourceComponent2 = mock(DiscardResourceComponent.class);
        when(mockResourceComponent2.getCount()).thenReturn(1);
        when(mockResourceComponent2.getResource()).thenReturn(Resources.GRAIN);
        spyYearOfPlentyComponent.resourceComponents.add(mockResourceComponent2);

        // Call the method
        spyYearOfPlentyComponent.handleYearOfPlentyAction();
        waitForFxEvents();

        // Verify devCardService.sendYearOfPlenty was called with the correct resources
        verify(spyYearOfPlentyComponent.devCardService, times(1)).sendYearOfPlenty(resourcesMapCaptor.capture());
        Map<Resources, Integer> capturedResources = resourcesMapCaptor.getValue();
        assertEquals(2, capturedResources.size());
        assertEquals(1, capturedResources.get(Resources.BRICK));
        assertEquals(1, capturedResources.get(Resources.GRAIN));

        // Verify closeComponent was called
        verify(spyYearOfPlentyComponent, times(1)).closeComponent();
    }
}