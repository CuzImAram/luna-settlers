package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.token.*;
import de.uniks.stp25.settletp.services.*;
import de.uniks.stp25.settletp.util.*;
import io.reactivex.rxjava3.disposables.*;
import java.util.*;
import java.util.Map;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;
import org.fulib.fx.constructs.forloop.*;
import org.fulib.fx.controller.*;

@Component(view = "GameLobbyMapMenuComponent.fxml")
public class GameLobbyMapMenuComponent extends StackPane {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(GameLobbyMapMenuComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public Button confirmButton;
    @FXML
    public TilePane mapItemListPane;
    @FXML
    public Label messageLabel;
    @FXML
    public StackPane loadingPane;
    @FXML
    public ProgressIndicator loadingIndicator;
    @FXML
    public ScrollPane scrollPane;
    @FXML
    public Button loadMoreButton;
    @FXML
    public HBox loadMoreContainer;

    /* __________ Injects __________ */
    @Inject
    TokenProvider tokenProvider;
    @Inject
    public Provider<GameLobbyMapMenuItemComponent> mapMenuItemComponentProvider;
    @Inject
    public FxFor fxFor;

    /* __________ Params __________ */
    @Param("overlayPane")
    public StackPane overlayPane;
    @Param("subscriber")
    public Subscriber subscriber;
    @Param("gameCache")
    public GameCache gameCache;
    @Param("mapTemplateCache")
    public MapTemplateCache mapTemplateCache;

    /* __________ Vars __________ */
    private final List<MapTemplate> selectedMaps = new ArrayList<>();
    private static final int MAX_SELECTION = 3;
    private Runnable onConfirmCallback;
    private final ObservableList<MapTemplate> mapTemplateList = FXCollections.observableArrayList();

    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public GameLobbyMapMenuComponent() {
    }

    /* __________ Methods __________ */

    @OnRender
    public void onRender() {
        // Initialize message label as hidden
        messageLabel.setVisible(false);

        // Set up confirm button action
        confirmButton.setOnAction(event -> onConfirmSelection());

        // Set up load more button action
        loadMoreButton.setOnAction(event -> handleLoadMoreButton());

        // Show loading indicator initially
        showLoadingState();

        // Load maps asynchronously
        loadMapsAsynchronously();
    }

    /**
     * Shows the loading state with progress indicator
     */
    private void showLoadingState() {
        loadingPane.setVisible(true);
        scrollPane.setVisible(false);
        loadingIndicator.setVisible(true);
    }

    /**
     * Shows the maps list and hides loading indicator
     */
    private void showMapsState() {
        loadingPane.setVisible(false);
        scrollPane.setVisible(true);
        loadingIndicator.setVisible(false);
    }

    /**
     * Handles the Load More button click to load additional map batches
     */
    private void handleLoadMoreButton() {
        if (mapTemplateCache != null && mapTemplateCache.hasMoreBatches()) {
            // Disable button while loading
            loadMoreButton.setDisable(true);
            loadMoreButton.setText("Loading...");

            // Store current map count to detect new additions
            int currentMapCount = mapTemplateList.size();

            // Load next batch
            boolean loaded = mapTemplateCache.loadNextBatch();

            if (loaded) {
                log.info("GameLobby", "Loading batch {}/{}",
                    mapTemplateCache.getLoadedBatchCount(),
                    mapTemplateCache.getTotalBatchCount());

                // The cache listener will handle adding new maps to mapTemplateList
                // We just need to wait for the batch loading to complete and then update the button

                // Create a one-time listener for this specific batch load
                javafx.beans.value.ChangeListener<Boolean> batchLoadingListener = new javafx.beans.value.ChangeListener<Boolean>() {
                    @Override
                    public void changed(javafx.beans.value.ObservableValue<? extends Boolean> obs, Boolean oldVal, Boolean newVal) {
                        if (!newVal) { // Batch loading finished
                            javafx.application.Platform.runLater(() -> {
                                // Add any new maps that weren't already in the displayed list
                                for (MapTemplate template : mapTemplateCache.templates) {
                                    if (!mapTemplateList.contains(template)) {
                                        mapTemplateList.add(template);
                                    }
                                }

                                // Re-render the map list to show new maps
                                renderMapList();

                                // Re-enable and update button
                                loadMoreButton.setDisable(false);
                                loadMoreButton.setText("Load More Maps");
                                updateLoadMoreButtonVisibility();

                                // Log the result
                                int newMapCount = mapTemplateList.size();
                                log.info("GameLobby", "Added {} new maps to display (total: {})",
                                    newMapCount - currentMapCount, newMapCount);
                            });

                            // Remove this one-time listener
                            mapTemplateCache.batchLoadingProperty().removeListener(this);
                        }
                    }
                };

                // Add the one-time listener
                mapTemplateCache.batchLoadingProperty().addListener(batchLoadingListener);

            } else {
                // No more batches, hide button
                javafx.application.Platform.runLater(() -> {
                    loadMoreContainer.setVisible(false);
                    loadMoreButton.setDisable(false);
                    loadMoreButton.setText("Load More Maps");
                });
            }
        }
    }

    /**
     * Updates the visibility of the Load More button based on available batches
     */
    private void updateLoadMoreButtonVisibility() {
        if (mapTemplateCache != null) {
            boolean hasMore = mapTemplateCache.hasMoreBatches();
            loadMoreContainer.setVisible(hasMore);

            if (hasMore) {
                int loaded = mapTemplateCache.getLoadedBatchCount();
                int total = mapTemplateCache.getTotalBatchCount();
                loadMoreButton.setText(String.format("Load More Maps (%d/%d batches)", loaded, total));
            }
        }
    }

    /**
     * Loads maps asynchronously in the background
     */
    private void loadMapsAsynchronously() {
        // If mapTemplateCache is already initialized, use it directly
        if (mapTemplateCache.initializedProperty().get()) {
            // Maps are already available, populate immediately
            javafx.application.Platform.runLater(() -> {
                mapTemplateList.setAll(mapTemplateCache.templates);
                renderMapList();
                showMapsState();
                updateLoadMoreButtonVisibility();
            });
        } else {
            // Subscribe to cache initialization and populate when ready
            mapTemplateCache.initializedProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal) {
                    javafx.application.Platform.runLater(() -> {
                        // Load initial batch when cache is ready
                        mapTemplateList.setAll(mapTemplateCache.templates);
                        renderMapList();
                        showMapsState();
                        updateLoadMoreButtonVisibility();
                    });
                }
            });
        }

        // Listen for changes to the templates list directly to handle batch loading
        mapTemplateCache.templates.addListener((javafx.collections.ListChangeListener<MapTemplate>) change -> {
            javafx.application.Platform.runLater(() -> {
                boolean shouldRender = false;
                while (change.next()) {
                    if (change.wasAdded()) {
                        for (MapTemplate template : change.getAddedSubList()) {
                            if (!mapTemplateList.contains(template)) {
                                mapTemplateList.add(template);
                                shouldRender = true;
                            }
                        }
                    }
                }

                // Show maps state on first batch and re-render when new maps are added
                if (shouldRender) {
                    if (loadingPane.isVisible()) {
                        // First batch arrived, show the maps view
                        showMapsState();
                        updateLoadMoreButtonVisibility();
                    }
                    renderMapList();

                    // Log progress
                    int displayedMaps = mapTemplateList.size();
                    int loadedBatches = mapTemplateCache.getLoadedBatchCount();
                    int totalBatches = mapTemplateCache.getTotalBatchCount();
                    log.debug("GameLobby", "Displaying {} maps from batch {}/{}",
                        displayedMaps, loadedBatches, totalBatches);
                }
            });
        });
    }

    public void renderMapList() {
        mapTemplateList.sort((m1, m2) -> m2.createdAt().compareTo(m1.createdAt()));
        // Ensure TilePane fills the ScrollPane viewport
        mapItemListPane.prefWidthProperty().unbind();
        mapItemListPane.prefWidthProperty().bind(this.widthProperty());
        mapItemListPane.prefHeightProperty().unbind();
        mapItemListPane.prefHeightProperty().bind(this.heightProperty());
        mapItemListPane.getChildren().clear();
        try {
            Disposable disposable = fxFor.of(
                    mapItemListPane,
                    mapTemplateList,
                    mapMenuItemComponentProvider,
                    Map.of(
                        "overlayPane", overlayPane,
                        "gameCache", gameCache,
                        "subscriber", subscriber,
                        "mapTemplateCache", mapTemplateCache,
                        "mapTemplateList", mapTemplateList,
                        "parentComponent", this
                    ),
                    (node, template) ->
                        log.info("GameLobby", "Adding template: {}", template)
                )
                .disposable();
            subscriber.subscribe(disposable);
        } catch (Exception e) {
            log.error("GameLobby", "FxFor failed", e);
        }
    }

    /**
     * Attempts to select a map template. Returns true if successful, false if limit reached.
     */
    public boolean selectMap(MapTemplate mapTemplate) {
        if (selectedMaps.contains(mapTemplate)) {
            return true; // Already selected
        }

        if (selectedMaps.size() >= MAX_SELECTION) {
            // Show error message
            messageLabel.setText("You can only choose up to three maps.");
            messageLabel.setVisible(true);
            return false;
        }

        selectedMaps.add(mapTemplate);
        messageLabel.setVisible(false); // Hide any previous error message
        log.info("GameLobby", "Selected map: {} (Total: {})", mapTemplate.name(),
            selectedMaps.size());
        return true;
    }

    /**
     * Deselects a map template.
     */
    public void deselectMap(MapTemplate mapTemplate) {
        selectedMaps.remove(mapTemplate);
        messageLabel.setVisible(false); // Hide any error message
        log.info("GameLobby", "Deselected map: {} (Total: {})", mapTemplate.name(),
            selectedMaps.size());
    }

    /**
     * Checks if a map template is currently selected.
     */
    public boolean isMapSelected(MapTemplate mapTemplate) {
        return selectedMaps.contains(mapTemplate);
    }

    public void setOnConfirmCallback(Runnable callback) {
        this.onConfirmCallback = callback;
    }

    /**
     * Gets the list of currently selected maps.
     */
    public List<MapTemplate> getSelectedMaps() {
        return new ArrayList<>(selectedMaps);
    }

    /**
     * Called when the confirm button is clicked.
     */
    private void onConfirmSelection() {
        log.info("GameLobby", "Confirmed selection of {} maps:", selectedMaps.size());
        for (MapTemplate map : selectedMaps) {
            log.info("GameLobby", "  - {}", map.name());
        }

        if (onConfirmCallback != null) {
            onConfirmCallback.run();
        }

        overlayPane.getChildren().remove(this);
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }
}
