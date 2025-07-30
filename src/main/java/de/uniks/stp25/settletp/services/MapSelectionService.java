package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.controller.menu.components.GameLobbyMapSelectItemComponent;
import de.uniks.stp25.settletp.controller.menu.components.GameSettingsComponent;
import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.rest.MessageService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.List;
import java.util.Map;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

public class MapSelectionService {

    public static final AppLogger log = AppLogger.of(MapSelectionService.class);
    // Map selection message constants
    private static final String MAP_SELECTION_MESSAGE_PREFIX = "##MAPSELECTION##";

    @Inject
    public Subscriber subscriber;
    @Inject
    public WebSocketBus webSocketBus;

    @Inject
    public MessageService messageService;
    @Inject
    public Provider<GameLobbyMapSelectItemComponent> mapSelectItemComponentProvider;
    @Inject
    public FulibFxApp app;
    private HBox mapContainer;
    private StackPane overlayPane;
    private GameSettingsComponent gameSettingsComponent;
    private GameCache gameCache;
    private MapTemplateCache mapTemplateCache;

    @Inject // for dagger
    public MapSelectionService() {
    }

    /**
     * Subscribes to map selection messages from the WebSocket.
     */
    public void subscribeToMapSelectionMessages() {
        subscriber.subscribe(
            webSocketBus.gameMessageEvents(event -> event.event().contains(gameCache.get()._id()))
                .filter(event -> event.data().body().startsWith(MAP_SELECTION_MESSAGE_PREFIX))
                .subscribe(
                    this::handleMapSelectionMessage,
                    err -> log.error("MapSelection", "Error handling map selection message: {}",
                        err)
                )
        );
    }

    /**
     * Handles incoming map selection messages.
     */
    private void handleMapSelectionMessage(
        de.uniks.stp25.settletp.model.network.Event<de.uniks.stp25.settletp.model.Message> event) {
        try {
            String messageBody = event.data().body();
            String[] parts = messageBody.split("\\|");
            if (parts.length < 2 && parts[0].equals(MAP_SELECTION_MESSAGE_PREFIX)) {
                log.info("MapSelection", "Received empty map selection message: {}", messageBody);
                javafx.application.Platform.runLater(() -> populateMapContainer(null));
                return; // Invalid message format
            }
            if (parts.length == 2 && parts[0].equals(MAP_SELECTION_MESSAGE_PREFIX)) {
                String mapIdsString = parts[1];
                String[] mapIds = mapIdsString.split(",");

                // Find the corresponding MapTemplate objects from the cache
                List<MapTemplate> selectedMaps = new java.util.ArrayList<>();
                for (String mapId : mapIds) {
                    mapTemplateCache.templates.stream()
                        .filter(template -> template._id().equals(mapId.trim()))
                        .findFirst()
                        .ifPresent(selectedMaps::add);
                }

                // Update UI on FX thread
                javafx.application.Platform.runLater(() -> populateMapContainer(selectedMaps));

                log.debug("MapSelection", "Processed map selection message with {} maps",
                    selectedMaps.size());
            }
        } catch (Exception e) {
            log.error("MapSelection", "Error parsing map selection message: {}", e.getMessage());
        }
    }

    /**
     * Sends a map selection message to all lobby members.
     */
    public void sendMapSelectionMessage(List<MapTemplate> selectedMaps) {
        String gameId = gameCache.get()._id();
        StringBuilder mapIds = new StringBuilder();

        for (int i = 0; i < selectedMaps.size(); i++) {
            mapIds.append(selectedMaps.get(i)._id());
            if (i < selectedMaps.size() - 1) {
                mapIds.append(",");
            }
        }

        String message = String.format("%s|%s", MAP_SELECTION_MESSAGE_PREFIX, mapIds);

        subscriber.subscribe(
            messageService.createMessage("games", gameId, message)
                .subscribe(
                    sent -> log.debug("MapSelection", "Map selection message sent successfully"),
                    err -> log.error("MapSelection", "Error sending map selection message: {}", err)
                )
        );
    }

    /**
     * Populates the mapContainer with GameLobbyMapSelectItemComponents for the given maps. This
     * method is called both locally (by host) and remotely (by message handler).
     */
    public void populateMapContainer(List<MapTemplate> selectedMaps) {
        // Clear the current map container
        mapContainer.getChildren().clear();

        if (selectedMaps == null) {
            log.info("GameLobby", "No maps selected, clearing mapContainer");
            // If no maps are selected, just return
            return;
        }

        log.info("GameLobby", "Populating mapContainer with {} selected maps", selectedMaps.size());

        // Add an initial spacer region for proper spacing
        Region spacer = new Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        mapContainer.getChildren().add(spacer);

        // Add each selected map as a GameLobbyMapSelectItemComponent
        for (MapTemplate mapTemplate : selectedMaps) {
            GameLobbyMapSelectItemComponent mapSelectItem = mapSelectItemComponentProvider.get();

            // Initialize the component with necessary parameters
            app.initAndRender(mapSelectItem, Map.of(
                "overlayPane", overlayPane,
                "subscriber", subscriber,
                "gameCache", gameCache,
                "mapTemplate", mapTemplate
            ));

            // Add to the container
            mapContainer.getChildren().add(mapSelectItem);

            // Add more spacer regions for proper spacing
            Region s = new Region();
            HBox.setHgrow(s, javafx.scene.layout.Priority.ALWAYS);
            mapContainer.getChildren().add(s);

            log.info("GameLobby", "Added map to container: {}", mapTemplate.name());
        }

        // Update control states after map container changes
        // This will lock/unlock the map radius slider based on whether maps are out for voting
        gameSettingsComponent.updateControlStates();
    }

    /**
     * Determines the map ID with the highest vote count. In case of a tie, randomly selects one of
     * the tied maps.
     *
     * @return the ID of the selected map, or null if no maps are available for voting
     */
    public String getHighestVotedMapId() {

        if (mapContainer == null || mapContainer.getChildren().isEmpty()) {
            return null;
        }

        java.util.List<GameLobbyMapSelectItemComponent> mapComponents = new java.util.ArrayList<>();

        // Collect all map select item components from the mapContainer
        for (javafx.scene.Node child : mapContainer.getChildren()) {
            if (child instanceof GameLobbyMapSelectItemComponent mapComponent) {
                mapComponents.add(mapComponent);
            }
        }

        if (mapComponents.isEmpty()) {
            log.warn("GameLobby",
                "No map voting components found, cannot determine highest voted map");
            return null;
        }

        // Find the highest vote count
        int maxVotes = mapComponents.stream()
            .mapToInt(GameLobbyMapSelectItemComponent::getTotalVotes)
            .max()
            .orElse(0);

        // Get all maps with the maximum vote count
        java.util.List<GameLobbyMapSelectItemComponent> tiedMaps = mapComponents.stream()
            .filter(component -> component.getTotalVotes() == maxVotes)
            .toList();

        // Randomly select one from the tied maps
        java.util.Random random = new java.util.Random();
        GameLobbyMapSelectItemComponent selectedComponent = tiedMaps.get(
            random.nextInt(tiedMaps.size()));

        String selectedMapId = selectedComponent.getMapTemplate()._id();
        log.info("GameLobby", "Selected map {} with {} votes (from {} tied maps)",
            selectedComponent.getMapTemplate().name(), maxVotes, tiedMaps.size());

        return selectedMapId;
    }

    /**
     * Reconstructs the map voting state by checking existing chat messages for map selection
     * information. This is called when a player joins a lobby that already has maps selected for
     * voting.
     */
    public void reconstructMapVotingState() {
        String gameId = gameCache.get()._id();

        // If cache is empty, wait a bit and try again
        if (mapTemplateCache.templates.isEmpty()) {
            log.debug("MapSelection", "MapTemplateCache is empty, waiting for it to load...");

            // Schedule reconstruction to run after a short delay to allow cache to load
            javafx.application.Platform.runLater(() -> {
                // Wait 500ms and try again
                new Thread(() -> {
                    try {
                        Thread.sleep(500);
                        javafx.application.Platform.runLater(this::reconstructMapVotingState);
                    } catch (InterruptedException e) {
                        log.warn("MapSelection", "Reconstruction retry interrupted");
                    }
                }).start();
            });
            return;
        }

        subscriber.subscribe(
            messageService.getMessages("games", gameId)
                .subscribe(messageList -> {
                    // Process each message in the list
                    for (de.uniks.stp25.settletp.model.Message message : messageList) {
                        if (message.body().startsWith(MAP_SELECTION_MESSAGE_PREFIX)) {
                            String body = message.body();
                            String[] parts = body.split("\\|");

                            if (parts.length == 2 && parts[0].equals(
                                MAP_SELECTION_MESSAGE_PREFIX)) {
                                String mapIdsString = parts[1];
                                String[] mapIds = mapIdsString.split(",");

                                // Find the corresponding MapTemplate objects from the cache
                                List<MapTemplate> selectedMaps = new java.util.ArrayList<>();
                                for (String mapId : mapIds) {
                                    String trimmedMapId = mapId.trim();

                                    mapTemplateCache.templates.stream()
                                        .filter(template -> template._id().equals(trimmedMapId))
                                        .findFirst()
                                        .ifPresent(selectedMaps::add);
                                }

                                // Update UI on FX thread
                                javafx.application.Platform.runLater(
                                    () -> populateMapContainer(selectedMaps));

                                log.debug("MapSelection",
                                    "Reconstructed map voting state with {} maps",
                                    selectedMaps.size());

                                // Break after processing the first (most recent) map selection message
                                break;
                            }
                        }
                    }
                }, err -> log.error("MapSelection", "Error reconstructing map voting state: {}",
                    err))
        );
    }

    public void init(HBox mapContainer, StackPane overlayPane,
        GameSettingsComponent gameSettingsComponent, GameCache gameCache,
        MapTemplateCache mapTemplateCache) {
        log.info("MSS", "init MapSelectionService {}, {}, {}, {}, {}", mapContainer, overlayPane,
            gameSettingsComponent, gameCache, mapTemplateCache);
        this.mapContainer = mapContainer;
        this.overlayPane = overlayPane;
        this.gameSettingsComponent = gameSettingsComponent;
        this.gameCache = gameCache;
        this.mapTemplateCache = mapTemplateCache;
    }

    public void dispose() {
        log.info("MSS", "disposed MapSelectionService");
        this.subscriber.dispose();
        this.mapContainer = null;
        this.overlayPane = null;
        this.gameSettingsComponent = null;
        this.gameCache = null;
        this.mapTemplateCache = null;
    }
}
