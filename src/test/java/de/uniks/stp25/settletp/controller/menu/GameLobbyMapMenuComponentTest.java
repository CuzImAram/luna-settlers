package de.uniks.stp25.settletp.controller.menu;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.testfx.util.WaitForAsyncUtils.waitForFxEvents;

import de.uniks.stp25.settletp.controller.ControllerTest;
import de.uniks.stp25.settletp.controller.menu.components.GameLobbyMapMenuComponent;
import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.MapTemplateCache;
import java.util.List;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.fulib.fx.controller.Subscriber;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
public class GameLobbyMapMenuComponentTest extends ControllerTest {

    private GameLobbyMapMenuComponent mapMenuComponent;
    private MapTemplateCache mockMapTemplateCache;

    // Test map templates
    private final MapTemplate MAP_1 = new MapTemplate(
        "2023-01-01", "2023-01-01", "map1", "Test Map 1",
        "icon1", "Test map 1 description", "test-author", 0, null, null
    );

    private final MapTemplate MAP_2 = new MapTemplate(
        "2023-01-01", "2023-01-01", "map2", "Test Map 2",
        "icon2", "Test map 2 description", "test-author", 0, null, null
    );

    private final MapTemplate MAP_3 = new MapTemplate(
        "2023-01-01", "2023-01-01", "map3", "Test Map 3",
        "icon3", "Test map 3 description", "test-author", 0, null, null
    );

    private final MapTemplate MAP_4 = new MapTemplate(
        "2023-01-01", "2023-01-01", "map4", "Test Map 4",
        "icon4", "Test map 4 description", "test-author", 0, null, null
    );

    @Override
    public void start(Stage stage) throws Exception {
        super.start(stage);

        // Create mock MapTemplateCache
        mockMapTemplateCache = mock(MapTemplateCache.class);

        // Create the component using the correct provider method name
        mapMenuComponent = testComponent.gameLobbyMapMenuComponent().get();

        // Set up basic dependencies
        StackPane overlayPane = new StackPane();
        Subscriber subscriber = new Subscriber();
        GameCache gameCache = mock(GameCache.class);

        // Mock properties for proper initialization using ReadOnlyBooleanProperty
        javafx.beans.property.ReadOnlyBooleanProperty initialized = new SimpleBooleanProperty(true);
        javafx.beans.property.ReadOnlyBooleanProperty batchLoading = new SimpleBooleanProperty(false);

        // Use doReturn instead of when().thenReturn() to avoid type issues
        doReturn(initialized).when(mockMapTemplateCache).initializedProperty();
        doReturn(false).when(mockMapTemplateCache).hasMoreBatches();
        doReturn(1).when(mockMapTemplateCache).getLoadedBatchCount();
        doReturn(1).when(mockMapTemplateCache).getTotalBatchCount();
        doReturn(batchLoading).when(mockMapTemplateCache).batchLoadingProperty();

        // Create a real observable list for the templates since the field is final
        ObservableList<MapTemplate> templatesObservableList = FXCollections.observableArrayList();
        templatesObservableList.addAll(List.of(MAP_1, MAP_2, MAP_3, MAP_4));

        // This is the key fix - we need to make the mock return our real ObservableList
        // We can't mock the final field directly, but we can make the field accessible via reflection
        try {
            java.lang.reflect.Field templatesField = MapTemplateCache.class.getDeclaredField("templates");
            templatesField.setAccessible(true);
            templatesField.set(mockMapTemplateCache, templatesObservableList);
        } catch (Exception e) {
            // If reflection fails, try a different approach
            System.err.println("Warning: Could not set up MapTemplateCache.templates field properly: " + e.getMessage());
            // For tests, we can work around this by not calling methods that depend on the templates field
        }

        // Initialize the component with test data using the app's initAndRender method
        app.initAndRender(mapMenuComponent, java.util.Map.of(
            "overlayPane", overlayPane,
            "subscriber", subscriber,
            "gameCache", gameCache,
            "mapTemplateCache", mockMapTemplateCache
        ));

        // Initialize the observable list - start with empty list to avoid duplicates
        // The maps will be populated by the loadMapsAsynchronously method in individual tests
        mapMenuComponent.mapTemplateList = FXCollections.observableArrayList();

        app.show(mapMenuComponent);
    }

    @Test
    public void testHandleLoadMoreButton_LoadNextBatchFails() {
        // Mock cache to indicate more batches but loading fails
        when(mockMapTemplateCache.hasMoreBatches()).thenReturn(true);
        when(mockMapTemplateCache.loadNextBatch()).thenReturn(false);

        Button loadMoreButton = lookup("#loadMoreButton").query();
        HBox loadMoreContainer = lookup("#loadMoreContainer").query();

        // Click load more button
        interact(loadMoreButton::fire);
        waitForFxEvents();

        // Container should be hidden when loading fails
        assertFalse(loadMoreContainer.isVisible());
        // Button should be re-enabled
        assertFalse(loadMoreButton.isDisable());
        assertEquals("Load More Maps", loadMoreButton.getText());
    }

    @Test
    public void testHandleLoadMoreButton_NullCache() {
        // Set cache to null
        mapMenuComponent.mapTemplateCache = null;
        waitForFxEvents();

        Button loadMoreButton = lookup("#loadMoreButton").query();

        // Clicking should do nothing when cache is null
        interact(loadMoreButton::fire);
        waitForFxEvents();

        // Button state should remain unchanged
        assertFalse(loadMoreButton.isDisable());
    }

    @Test
    public void testUpdateLoadMoreButtonVisibility_HasMoreBatches() {
        // Mock cache with more batches
        when(mockMapTemplateCache.hasMoreBatches()).thenReturn(true);
        when(mockMapTemplateCache.getLoadedBatchCount()).thenReturn(2);
        when(mockMapTemplateCache.getTotalBatchCount()).thenReturn(5);

        // Manually call updateLoadMoreButtonVisibility
        interact(() -> {
            try {
                java.lang.reflect.Method method = GameLobbyMapMenuComponent.class.getDeclaredMethod("updateLoadMoreButtonVisibility");
                method.setAccessible(true);
                method.invoke(mapMenuComponent);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        waitForFxEvents();

        HBox loadMoreContainer = lookup("#loadMoreContainer").query();
        Button loadMoreButton = lookup("#loadMoreButton").query();

        assertTrue(loadMoreContainer.isVisible());
        assertEquals("Load More Maps (2/5 batches)", loadMoreButton.getText());
    }

    @Test
    public void testUpdateLoadMoreButtonVisibility_NoMoreBatches() {
        // Mock cache with no more batches
        when(mockMapTemplateCache.hasMoreBatches()).thenReturn(false);

        // Manually call updateLoadMoreButtonVisibility
        interact(() -> {
            try {
                java.lang.reflect.Method method = GameLobbyMapMenuComponent.class.getDeclaredMethod("updateLoadMoreButtonVisibility");
                method.setAccessible(true);
                method.invoke(mapMenuComponent);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        waitForFxEvents();

        HBox loadMoreContainer = lookup("#loadMoreContainer").query();
        assertFalse(loadMoreContainer.isVisible());
    }

    @Test
    public void testUpdateLoadMoreButtonVisibility_NullCache() {
        // Set cache to null
        mapMenuComponent.mapTemplateCache = null;
        waitForFxEvents();

        // Should not throw exception when cache is null
        assertDoesNotThrow(() -> {
            interact(() -> {
                try {
                    java.lang.reflect.Method method = GameLobbyMapMenuComponent.class.getDeclaredMethod("updateLoadMoreButtonVisibility");
                    method.setAccessible(true);
                    method.invoke(mapMenuComponent);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            });
            waitForFxEvents();
        });

        // Container should remain hidden
        HBox loadMoreContainer = lookup("#loadMoreContainer").query();
        assertFalse(loadMoreContainer.isVisible());
    }

    @Test
    public void testShowLoadingState() {
        // Call showLoadingState
        interact(() -> {
            try {
                java.lang.reflect.Method method = GameLobbyMapMenuComponent.class.getDeclaredMethod("showLoadingState");
                method.setAccessible(true);
                method.invoke(mapMenuComponent);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        waitForFxEvents();

        // Verify loading state is shown
        assertTrue(lookup("#loadingPane").query().isVisible());
        assertFalse(lookup("#scrollPane").query().isVisible());
        assertTrue(lookup("#loadingIndicator").query().isVisible());
    }

    @Test
    public void testShowMapsState() {
        // First set to loading state
        interact(() -> {
            try {
                java.lang.reflect.Method showLoading = GameLobbyMapMenuComponent.class.getDeclaredMethod("showLoadingState");
                showLoading.setAccessible(true);
                showLoading.invoke(mapMenuComponent);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        waitForFxEvents();

        // Then call showMapsState
        interact(() -> {
            try {
                java.lang.reflect.Method method = GameLobbyMapMenuComponent.class.getDeclaredMethod("showMapsState");
                method.setAccessible(true);
                method.invoke(mapMenuComponent);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        waitForFxEvents();

        // Verify maps state is shown
        assertFalse(lookup("#loadingPane").query().isVisible());
        assertTrue(lookup("#scrollPane").query().isVisible());
        assertFalse(lookup("#loadingIndicator").query().isVisible());
    }
}