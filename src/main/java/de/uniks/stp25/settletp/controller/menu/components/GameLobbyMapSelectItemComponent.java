package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.rest.MessageService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.MapTemplateUtil;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Component(view = "GameLobbyMapSelectItemComponent.fxml")
public class GameLobbyMapSelectItemComponent extends StackPane {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(GameLobbyMapSelectItemComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public ImageView mapImage;
    @FXML
    public Label voteCountLabel;
    @FXML
    public ImageView upvoteButton;
    @FXML
    public ImageView downvoteButton;

    /* __________ Injects __________ */
    @Inject
    TokenProvider tokenProvider;
    @Inject
    public WebSocketBus webSocketBus;
    @Inject
    public MessageService messageService;

    /* __________ Params __________ */
    @Param("overlayPane")
    public StackPane overlayPane;
    @Param("gameCache")
    public GameCache gameCache;
    @Param("subscriber")
    public Subscriber subscriber;
    @Param("mapTemplate")
    public MapTemplate mapTemplate;
    @Param("parentComponent")
    public GameLobbyMapMenuComponent parentComponent;

    // Track votes per user for this map
    private final Map<String, Integer> userVotes = new HashMap<>(); // userId -> vote (1 for upvote, -1 for downvote, 0 for no vote)
    private int totalVotes = 0;

    // Voting message constants
    private static final String VOTE_MESSAGE_PREFIX = "##MAPVOTE##";

    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public GameLobbyMapSelectItemComponent() {
    }

    /* __________ Methods __________ */

    @OnRender
    public void onRender() {
        // Set up vote button handlers
        upvoteButton.setOnMouseClicked(event -> handleUpvote());
        downvoteButton.setOnMouseClicked(event -> handleDownvote());

        // Set up vote count label click handler for vote reset
        voteCountLabel.setOnMouseClicked(event -> handleVoteReset());

        // Add tooltip to vote count label
        Tooltip resetTooltip = new Tooltip("reset vote");
        Tooltip.install(voteCountLabel, resetTooltip);

        // Set up hover effects for vote buttons
        setupVoteButtonHoverEffects();

        // Load map image and name
        if (mapTemplate != null) {
            updateMapDisplay();
        }

        // Subscribe to voting messages
        subscribeToVoteMessages();

        // Reconstruct vote history from existing messages
        reconstructVoteHistory();

        // Initialize vote display
        updateVoteDisplay();
    }

    /**
     * Updates the map image and related display elements.
     */
    private void updateMapDisplay() {
        // Set map image
        if (mapTemplate.icon() != null) {
            mapImage.setImage(MapTemplateUtil.loadMapTemplate(mapTemplate.icon(), 164, 164));
        } else {
            // Use fallback image
            mapImage.setImage(new Image(Objects.requireNonNull(
                getClass().getResourceAsStream(
                    "/de/uniks/stp25/settletp/assets/icons/undefined-map-icon.png"))));
        }
    }

    /**
     * Handles upvote button click.
     */
    private void handleUpvote() {
        String currentUserId = tokenProvider.getCurrentUser()._id();
        int currentVote = userVotes.getOrDefault(currentUserId, 0);

        if (currentVote == 1) {
            // Already upvoted, remove vote
            removeVote(currentUserId);
        } else {
            // Add or change to upvote
            setVote(currentUserId, 1);
        }
    }

    /**
     * Handles downvote button click.
     */
    private void handleDownvote() {
        String currentUserId = tokenProvider.getCurrentUser()._id();
        int currentVote = userVotes.getOrDefault(currentUserId, 0);

        if (currentVote == -1) {
            // Already downvoted, remove vote
            removeVote(currentUserId);
        } else {
            // Add or change to downvote
            setVote(currentUserId, -1);
        }
    }

    /**
     * Sets a vote for a user and sends vote message.
     */
    private void setVote(String userId, int vote) {
        int previousVote = userVotes.getOrDefault(userId, 0);
        userVotes.put(userId, vote);

        // Update total votes
        totalVotes = totalVotes - previousVote + vote;

        // Send vote message
        sendVoteMessage(userId, vote);

        // Update UI
        updateVoteDisplay();
        updateVoteButtonStates();

        log.info("MapVote", "User {} voted {} for map {}", userId, vote, mapTemplate.name());
    }

    /**
     * Removes a vote for a user.
     */
    private void removeVote(String userId) {
        int previousVote = userVotes.getOrDefault(userId, 0);
        userVotes.remove(userId);

        // Update total votes
        totalVotes -= previousVote;

        // Send remove vote message
        sendVoteMessage(userId, 0);

        // Update UI
        updateVoteDisplay();
        updateVoteButtonStates();

        log.info("MapVote", "User {} removed vote for map {}", userId, mapTemplate.name());
    }

    /**
     * Sends a vote message through the chat system.
     */
    private void sendVoteMessage(String userId, int vote) {
        String gameId = gameCache.get()._id();
        String message = String.format("%s|%s|%s|%d", VOTE_MESSAGE_PREFIX, mapTemplate._id(),
            userId, vote);

        subscriber.subscribe(
            messageService.createMessage("games", gameId, message)
                .subscribe(
                    sent -> log.debug("MapVote", "Vote message sent successfully"),
                    err -> log.error("MapVote", "Error sending vote message: {}", err)
                )
        );
    }

    /**
     * Subscribes to vote messages from the WebSocket.
     */
    private void subscribeToVoteMessages() {
        subscriber.subscribe(
            webSocketBus.gameMessageEvents(event -> event.event().contains(gameCache.get()._id()))
                .filter(event -> event.data().body().startsWith(VOTE_MESSAGE_PREFIX))
                .subscribe(
                    this::handleVoteMessage,
                    err -> log.error("MapVote", "Error handling vote message: {}", err)
                )
        );
    }

    /**
     * Reconstructs the vote history for the map from existing messages.
     */
    private void reconstructVoteHistory() {
        // Clear existing votes
        userVotes.clear();
        totalVotes = 0;

        // Fetch and process all messages for the game
        String gameId = gameCache.get()._id();
        subscriber.subscribe(
            messageService.getMessages("games", gameId)
                .subscribe(
                    messages -> {
                        for (de.uniks.stp25.settletp.model.Message message : messages) {
                            String messageBody = message.body();
                            if (messageBody.startsWith(VOTE_MESSAGE_PREFIX)) {
                                String[] parts = messageBody.split("\\|");
                                if (parts.length == 4 && parts[0].equals(VOTE_MESSAGE_PREFIX)) {
                                    String mapId = parts[1];
                                    String userId = parts[2];
                                    int vote = Integer.parseInt(parts[3]);

                                    // Only process votes for this map
                                    if (mapTemplate._id().equals(mapId)) {
                                        userVotes.put(userId, vote);
                                        totalVotes += vote;
                                    }
                                }
                            }
                        }

                        // Update UI after processing messages
                        javafx.application.Platform.runLater(() -> {
                            updateVoteDisplay();
                            updateVoteButtonStates();
                        });
                    },
                    err -> log.error("MapVote", "Error fetching messages: {}", err)
                )
        );
    }

    /**
     * Handles incoming vote messages.
     */
    private void handleVoteMessage(
        de.uniks.stp25.settletp.model.network.Event<de.uniks.stp25.settletp.model.Message> event) {
        try {
            String messageBody = event.data().body();
            String[] parts = messageBody.split("\\|");

            if (parts.length == 4 && parts[0].equals(VOTE_MESSAGE_PREFIX)) {
                String mapId = parts[1];
                String userId = parts[2];
                int vote = Integer.parseInt(parts[3]);

                // Only handle votes for this specific map
                if (mapTemplate._id().equals(mapId)) {
                    // Update vote tracking
                    int previousVote = userVotes.getOrDefault(userId, 0);

                    if (vote == 0) {
                        userVotes.remove(userId);
                    } else {
                        userVotes.put(userId, vote);
                    }

                    // Update total votes
                    totalVotes = totalVotes - previousVote + vote;

                    // Update UI on FX thread
                    javafx.application.Platform.runLater(() -> {
                        updateVoteDisplay();
                        updateVoteButtonStates();
                    });

                    log.debug("MapVote", "Processed vote message: user={}, vote={}, map={}", userId,
                        vote, mapTemplate.name());
                }
            }
        } catch (Exception e) {
            log.error("MapVote", "Error parsing vote message: {}", e.getMessage());
        }
    }

    /**
     * Updates the vote count display.
     */
    private void updateVoteDisplay() {
        if (voteCountLabel != null) {
            voteCountLabel.setText(String.valueOf(totalVotes));
        }
    }

    /**
     * Updates the visual state of vote buttons based on current user's vote.
     */
    private void updateVoteButtonStates() {
        String currentUserId = tokenProvider.getCurrentUser()._id();
        int currentVote = userVotes.getOrDefault(currentUserId, 0);

        // Update button opacity to show current state
        if (upvoteButton != null) {
            upvoteButton.setOpacity(currentVote == 1 ? 1.0 : 0.5);
        }

        if (downvoteButton != null) {
            downvoteButton.setOpacity(currentVote == -1 ? 1.0 : 0.5);
        }

        // Enable/disable buttons based on vote status
        if (currentVote != 0) {
            disableVoteButtons();
        } else {
            enableVoteButtons();
        }
    }

    /**
     * Disables the vote buttons.
     */
    private void disableVoteButtons() {
        upvoteButton.setDisable(true);
        downvoteButton.setDisable(true);
    }

    /**
     * Enables the vote buttons.
     */
    private void enableVoteButtons() {
        upvoteButton.setDisable(false);
        downvoteButton.setDisable(false);
    }

    /**
     * Handles vote reset when the vote count label is clicked.
     */
    private void handleVoteReset() {
        String currentUserId = tokenProvider.getCurrentUser()._id();
        int currentVote = userVotes.getOrDefault(currentUserId, 0);

        if (currentVote != 0) {
            // Remove current vote
            removeVote(currentUserId);
        } else {
            // Re-enable voting buttons if no vote is cast
            enableVoteButtons();
        }
    }

    /**
     * Sets up hover effects for the upvote and downvote buttons.
     */
    private void setupVoteButtonHoverEffects() {
        // Set initial button images
        upvoteButton.setImage(new Image(Objects.requireNonNull(
            getClass().getResourceAsStream("/de/uniks/stp25/settletp/assets/icons/upvote.png"))));
        downvoteButton.setImage(new Image(Objects.requireNonNull(
            getClass().getResourceAsStream("/de/uniks/stp25/settletp/assets/icons/downvote.png"))));

        // Upvote button hover effects
        upvoteButton.setOnMouseEntered(event -> {
            if (!upvoteButton.isDisabled()) {
                upvoteButton.setImage(new Image(Objects.requireNonNull(
                    getClass().getResourceAsStream(
                        "/de/uniks/stp25/settletp/assets/icons/upvote-hover.png"))));
            }
        });

        upvoteButton.setOnMouseExited(
            event -> upvoteButton.setImage(new Image(Objects.requireNonNull(
                getClass().getResourceAsStream(
                    "/de/uniks/stp25/settletp/assets/icons/upvote.png")))));

        // Downvote button hover effects
        downvoteButton.setOnMouseEntered(event -> {
            if (!downvoteButton.isDisabled()) {
                downvoteButton.setImage(new Image(Objects.requireNonNull(
                    getClass().getResourceAsStream(
                        "/de/uniks/stp25/settletp/assets/icons/downvote-hover.png"))));
            }
        });

        downvoteButton.setOnMouseExited(
            event -> downvoteButton.setImage(new Image(Objects.requireNonNull(
                getClass().getResourceAsStream(
                    "/de/uniks/stp25/settletp/assets/icons/downvote.png")))));
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

    /**
     * Gets the total vote count for this map.
     *
     * @return the total vote count (positive votes minus negative votes)
     */
    public int getTotalVotes() {
        return totalVotes;
    }

    /**
     * Gets the map template associated with this component.
     *
     * @return the map template
     */
    public MapTemplate getMapTemplate() {
        return mapTemplate;
    }
}
