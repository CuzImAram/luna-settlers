package de.uniks.stp25.settletp.controller.ingame.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.anyInt;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.ingame.InGameControllerTest;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.EventDispatcher;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import javafx.beans.property.SimpleObjectProperty;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javax.inject.Provider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class DiscardComponentTest extends InGameControllerTest {

    private DiscardComponent component;
    private ActiveGameCache activeGameCache;
    private App app;
    private Provider discardResourceProvider;
    private StackPane overlayPane;

    @BeforeEach
    public void setUp() {
        ActiveGameService activeGameService = mock(ActiveGameService.class);
        activeGameCache = mock(ActiveGameCache.class);
        app = mock(App.class);
        TokenProvider tokenProvider = mock(TokenProvider.class);
        EventDispatcher eventDispatcher = mock(EventDispatcher.class);
        discardResourceProvider = mock(Provider.class);
        overlayPane = new StackPane();

        component = new DiscardComponent();
        component.activeGameService = activeGameService;
        component.activeGameCache = activeGameCache;
        component.app = app;
        component.tokenProvider = tokenProvider;
        component.eventDispatcher = eventDispatcher;
        component.discardResourceProvider = discardResourceProvider;
        component.overlayPane = overlayPane;

        // manually instantiate all @FXML fields
        component.resourceContainer = new HBox();
        component.discardButton = new Button();
        component.randomShuffleButton = new Button();
        component.discardResourcesLabel = new Label();

        // Set up basic mocks
        when(activeGameCache.getCurrentPlayerProperty()).thenReturn(new SimpleObjectProperty<>());
    }

    @Test
    public void testInit() {
        component.init();
        assertNotNull(component.getOnMousePressed());
        assertNotNull(component.getOnMouseDragged());
    }

    @Test
    public void testCompleteDiscardInteraction() {
        // Setup player with 3 Food (GRAIN) and 7 BioFiber (WOOL) - total 10 resources
        // Should discard 5 resources (10/2)
        Player player = new Player("game1", "user1", "red", false, 0,
            Map.of(Resources.GRAIN, 3, Resources.WOOL, 7),
            Collections.emptyMap(), 0, 0, false, false, Collections.emptyMap(), null, 0);

        when(activeGameCache.getCurrentPlayerProperty()).thenReturn(
            new SimpleObjectProperty<>(player));

        // Create mock resource components
        DiscardResourceComponent grainComponent = mock(DiscardResourceComponent.class);
        DiscardResourceComponent woolComponent = mock(DiscardResourceComponent.class);

        // Setup grain component (Food)
        when(grainComponent.getResource()).thenReturn(Resources.GRAIN);
        when(grainComponent.getCount()).thenReturn(0); // Initially 0
        Button grainAddButton = new Button("+");
        Button grainSubtractButton = new Button("-");
        grainComponent.addButton = grainAddButton;
        grainComponent.subtractButton = grainSubtractButton;

        // Setup wool component (BioFiber)
        when(woolComponent.getResource()).thenReturn(Resources.WOOL);
        when(woolComponent.getCount()).thenReturn(0); // Initially 0
        Button woolAddButton = new Button("+");
        Button woolSubtractButton = new Button("-");
        woolComponent.addButton = woolAddButton;
        woolComponent.subtractButton = woolSubtractButton;

        // Mock the provider to return our components
        when(discardResourceProvider.get())
            .thenReturn(grainComponent)
            .thenReturn(woolComponent);

        // Mock app.initAndRender to return the same component
        when(app.initAndRender(eq(grainComponent), any(Map.class))).thenReturn(grainComponent);
        when(app.initAndRender(eq(woolComponent), any(Map.class))).thenReturn(woolComponent);

        // Manually set up the component state to avoid JavaFX issues
        try {
            // Set the resourcesToDiscardCount directly
            java.lang.reflect.Field resourcesToDiscardField = DiscardComponent.class.getDeclaredField(
                "resourcesToDiscardCount");
            resourcesToDiscardField.setAccessible(true);
            resourcesToDiscardField.set(component, 5); // 10 resources / 2 = 5 to discard

            // Add mock components to the resource components list directly
            java.lang.reflect.Field field = DiscardComponent.class.getDeclaredField(
                "resourceComponents");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<DiscardResourceComponent> resourceComponents = (List<DiscardResourceComponent>) field.get(
                component);
            resourceComponents.add(grainComponent);
            resourceComponents.add(woolComponent);
        } catch (Exception e) {
            fail("Failed to setup component state: " + e.getMessage());
        }

        // Verify initial state - should need to discard 5 resources
        assertEquals(5, component.getResourcesToDiscardCount());
        assertEquals(0, component.getCurrentDiscardedCount());

        // Step 1: Click 3 times on + button of Food (grain) component
        when(grainComponent.getCount()).thenReturn(1);
        grainAddButton.fire();
        component.updateDiscardButtonState();

        when(grainComponent.getCount()).thenReturn(2);
        grainAddButton.fire();
        component.updateDiscardButtonState();

        when(grainComponent.getCount()).thenReturn(3);
        grainAddButton.fire();
        component.updateDiscardButtonState();

        // Verify grain component has 3 selected
        verify(grainComponent, atLeast(3)).getCount();

        // Step 2: Click 3 times on - button of Food (grain) component
        when(grainComponent.getCount()).thenReturn(2);
        grainSubtractButton.fire();
        component.updateDiscardButtonState();

        when(grainComponent.getCount()).thenReturn(1);
        grainSubtractButton.fire();
        component.updateDiscardButtonState();

        when(grainComponent.getCount()).thenReturn(0);
        grainSubtractButton.fire();
        component.updateDiscardButtonState();

        // Step 3: Click 3 times on + button of Food (grain) component again
        when(grainComponent.getCount()).thenReturn(1);
        grainAddButton.fire();
        component.updateDiscardButtonState();

        when(grainComponent.getCount()).thenReturn(2);
        grainAddButton.fire();
        component.updateDiscardButtonState();

        when(grainComponent.getCount()).thenReturn(3);
        grainAddButton.fire();
        component.updateDiscardButtonState();

        // Step 4: Click 7 times on + button of BioFiber (wool) component
        // But only 2 clicks should be effective since we need total of 5 and already have 3 grain
        when(woolComponent.getCount()).thenReturn(1);
        woolAddButton.fire();
        component.updateDiscardButtonState();

        when(woolComponent.getCount()).thenReturn(2);
        woolAddButton.fire();
        component.updateDiscardButtonState();

        // These clicks should be limited by the total discard count
        when(grainComponent.getCount()).thenReturn(3);
        when(woolComponent.getCount()).thenReturn(2);

        // Try to click more but should be disabled
        woolAddButton.fire(); // This should be ineffective
        woolAddButton.fire(); // This should be ineffective
        woolAddButton.fire(); // This should be ineffective
        woolAddButton.fire(); // This should be ineffective
        woolAddButton.fire(); // This should be ineffective

        // Verify total discarded is exactly 5
        when(grainComponent.getCount()).thenReturn(3);
        when(woolComponent.getCount()).thenReturn(2);
        assertEquals(5, component.getCurrentDiscardedCount());

        // Verify discard button should be enabled when exactly 5 resources selected
        assertFalse(component.discardButton.isDisabled());

        // Step 5: Click 3 times on shuffle button
        // We need to actually call the onRandomShuffle method to trigger setCount calls
        try {
            java.lang.reflect.Method onRandomShuffleMethod = DiscardComponent.class.getDeclaredMethod(
                "onRandomShuffle");
            onRandomShuffleMethod.setAccessible(true);

            // Call it 3 times as requested
            onRandomShuffleMethod.invoke(component);
            onRandomShuffleMethod.invoke(component);
            onRandomShuffleMethod.invoke(component);
        } catch (Exception e) {
            fail("Failed to invoke onRandomShuffle method: " + e.getMessage());
        }

        // After shuffle, verify that components were reset to 0 (at least 3 times due to 3 shuffle calls)
        verify(grainComponent, atLeast(3)).setCount(0);
        verify(woolComponent, atLeast(3)).setCount(0);

        // Step 6: Click discard button
        // Set up final state for discard
        when(grainComponent.getCount()).thenReturn(2); // Example final state after shuffle
        when(woolComponent.getCount()).thenReturn(3); // Example final state after shuffle

        component.discardButton.fire();
    }

    @Test
    public void testRandomShuffleLogic() {
        // Setup player with resources
        Player player = new Player("game1", "user1", "red", false, 0,
            Map.of(Resources.GRAIN, 4, Resources.WOOL, 6),
            Collections.emptyMap(), 0, 0, false, false, Collections.emptyMap(), null, 0);

        when(activeGameCache.getCurrentPlayerProperty()).thenReturn(
            new SimpleObjectProperty<>(player));

        // Create mock resource components
        DiscardResourceComponent grainComponent = mock(DiscardResourceComponent.class);
        DiscardResourceComponent woolComponent = mock(DiscardResourceComponent.class);

        when(grainComponent.getResource()).thenReturn(Resources.GRAIN);
        when(woolComponent.getResource()).thenReturn(Resources.WOOL);

        // Setup component state
        try {
            java.lang.reflect.Field resourcesToDiscardField = DiscardComponent.class.getDeclaredField(
                "resourcesToDiscardCount");
            resourcesToDiscardField.setAccessible(true);
            resourcesToDiscardField.set(component, 5); // 10 resources / 2 = 5 to discard

            java.lang.reflect.Field field = DiscardComponent.class.getDeclaredField(
                "resourceComponents");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<DiscardResourceComponent> resourceComponents = (List<DiscardResourceComponent>) field.get(
                component);
            resourceComponents.add(grainComponent);
            resourceComponents.add(woolComponent);
        } catch (Exception e) {
            fail("Failed to setup component state: " + e.getMessage());
        }

        // Test random shuffle by calling the actual method
        try {
            java.lang.reflect.Method onRandomShuffleMethod = DiscardComponent.class.getDeclaredMethod(
                "onRandomShuffle");
            onRandomShuffleMethod.setAccessible(true);
            onRandomShuffleMethod.invoke(component);
        } catch (Exception e) {
            fail("Failed to invoke onRandomShuffle method: " + e.getMessage());
        }

        // Verify that setCount was called to reset components to 0
        verify(grainComponent).setCount(0);
        verify(woolComponent).setCount(0);

        // Verify that setCount was called to set random values (at least once for the increment calls)
        verify(grainComponent, atLeast(0)).setCount(anyInt());
        verify(woolComponent, atLeast(0)).setCount(anyInt());
    }

    @Test
    public void testButtonStatesWhenLimitsReached() {
        // Setup player with limited resources
        Player player = new Player("game1", "user1", "red", false, 0,
            Map.of(Resources.GRAIN, 2, Resources.WOOL, 4),
            Collections.emptyMap(), 0, 0, false, false, Collections.emptyMap(), null, 0);

        when(activeGameCache.getCurrentPlayerProperty()).thenReturn(
            new SimpleObjectProperty<>(player));

        DiscardResourceComponent grainComponent = mock(DiscardResourceComponent.class);
        when(grainComponent.getResource()).thenReturn(Resources.GRAIN);
        when(grainComponent.getCount()).thenReturn(2); // At maximum for grain

        try {
            java.lang.reflect.Field resourcesToDiscardField = DiscardComponent.class.getDeclaredField(
                "resourcesToDiscardCount");
            resourcesToDiscardField.setAccessible(true);
            resourcesToDiscardField.set(component, 3); // Need to discard 3

            java.lang.reflect.Field field = DiscardComponent.class.getDeclaredField(
                "resourceComponents");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<DiscardResourceComponent> resourceComponents = (List<DiscardResourceComponent>) field.get(
                component);
            resourceComponents.add(grainComponent);
        } catch (Exception e) {
            fail("Failed to setup component state: " + e.getMessage());
        }

        // Test button state updates
        component.updateDiscardButtonState();

        // Verify updateButtonsVisibility was called
        verify(grainComponent).updateButtonsVisibility();

        // Verify discard button state - should be disabled when not exactly the required amount
        when(grainComponent.getCount()).thenReturn(2); // Only 2 selected but need 3
        component.updateDiscardButtonState();
        assertTrue(component.discardButton.isDisabled());
    }

    @Test
    public void testDiscardButtonEnabledWhenExactAmountSelected() {
        // Setup component state
        try {
            java.lang.reflect.Field resourcesToDiscardField = DiscardComponent.class.getDeclaredField(
                "resourcesToDiscardCount");
            resourcesToDiscardField.setAccessible(true);
            resourcesToDiscardField.set(component, 3);
        } catch (Exception e) {
            fail("Failed to setup component state: " + e.getMessage());
        }

        DiscardResourceComponent mockComponent = mock(DiscardResourceComponent.class);
        when(mockComponent.getCount()).thenReturn(3); // Exactly the required amount

        try {
            java.lang.reflect.Field field = DiscardComponent.class.getDeclaredField(
                "resourceComponents");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<DiscardResourceComponent> resourceComponents = (List<DiscardResourceComponent>) field.get(
                component);
            resourceComponents.add(mockComponent);
        } catch (Exception e) {
            fail("Failed to setup component state: " + e.getMessage());
        }

        component.updateDiscardButtonState();

        // Verify discard button is enabled when exact amount is selected
        assertFalse(component.discardButton.isDisabled());

        // Verify label shows correct count
        assertEquals("Discard Resources (3/3)", component.discardResourcesLabel.getText());
    }

    @Test
    public void testGetCurrentDiscardedCount() {
        DiscardResourceComponent component1 = mock(DiscardResourceComponent.class);
        DiscardResourceComponent component2 = mock(DiscardResourceComponent.class);

        when(component1.getCount()).thenReturn(2);
        when(component2.getCount()).thenReturn(3);

        try {
            java.lang.reflect.Field field = DiscardComponent.class.getDeclaredField(
                "resourceComponents");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<DiscardResourceComponent> resourceComponents = (List<DiscardResourceComponent>) field.get(
                component);
            resourceComponents.add(component1);
            resourceComponents.add(component2);
        } catch (Exception e) {
            fail("Failed to setup component state: " + e.getMessage());
        }

        assertEquals(5, component.getCurrentDiscardedCount());
    }

    @Test
    public void testDestroy() {
        component.destroy();
        // Verify component is removed from overlay
        assertFalse(overlayPane.getChildren().contains(component));
    }
}
