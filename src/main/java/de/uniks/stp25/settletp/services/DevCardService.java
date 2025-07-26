package de.uniks.stp25.settletp.services;

import static de.uniks.stp25.settletp.model.enums.DevelopmentCardType.KNIGHT;
import static de.uniks.stp25.settletp.model.enums.DevelopmentCardType.MONOPOLY;
import static de.uniks.stp25.settletp.model.enums.DevelopmentCardType.NEW;
import static de.uniks.stp25.settletp.model.enums.DevelopmentCardType.ROAD_BUILDING;
import static de.uniks.stp25.settletp.model.enums.DevelopmentCardType.YEAR_OF_PLENTY;

import de.uniks.stp25.settletp.model.DevelopmentCard;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.EventDispatcher;
import de.uniks.stp25.settletp.util.EventUtil;
import java.util.EnumMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.controller.Subscriber;

@Singleton
public class DevCardService {

    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public Subscriber subscriber;
    @Inject
    public PioneersService pioneersService;
    final AppLogger log = AppLogger.of(DevCardService.class);
    @Inject
    BoardService boardService;
    @Inject
    public EventDispatcher eventDispatcher;
    @Inject
    public ActiveGameService activeGameService;

    @Inject
    public DevCardService() {
    }

    @OnInit
    public void init() {
        activeGameService.addDispatcher(this);
    }

    /**
     * Checks if the current player has enough resources to request a new development card. Verifies
     * that the player has 1 grain, 1 wool, and 1 ore.
     *
     * @return {@code true} if the player has enough resources, {@code false} otherwise.
     */
    public boolean requestNewCardCheck() {
        Player player = activeGameCache.getCurrentPlayerProperty().get();
        if (player == null || player.resources() == null) {
            return false;
        }
        Map<Resources, Integer> requiredResources = DevelopmentCardType.getCostCard();
        for (Map.Entry<Resources, Integer> entry : requiredResources.entrySet()) {
            int playerAmount = player.resources().getOrDefault(entry.getKey(), 0);
            if (playerAmount < entry.getValue()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Returns a map of resources that the player is missing to request a development card. If a
     * resource is not missing, it won't be included in the map. For example, if a player has 0
     * grain, 1 wool, and 0 ore, the map will contain: { GRAIN: 1, ORE: 1 }
     *
     * @return Map of missing resources and their amounts
     */
    public Map<Resources, Integer> getMissingResources() {
        Player player = activeGameCache.getCurrentPlayerProperty().get();
        if (player == null || player.resources() == null) {
            return DevelopmentCardType.getCostCard(); // All resources are missing
        }

        Map<Resources, Integer> missingResources = new EnumMap<>(Resources.class);
        Map<Resources, Integer> requiredResources = DevelopmentCardType.getCostCard();

        for (Map.Entry<Resources, Integer> entry : requiredResources.entrySet()) {
            int playerAmount = player.resources().getOrDefault(entry.getKey(), 0);
            int missingAmount = Math.max(0, entry.getValue() - playerAmount);
            if (missingAmount > 0) {
                missingResources.put(entry.getKey(), missingAmount);
            }
        }

        return missingResources;
    }

    /**
     * Requests a new development card from the server if the player has enough resources. This
     * method first checks if the player has the required resources using requestNewCardCheck(). If
     * successful, sends a "build" action with type "new" to the server.
     */
    public void requestNewCard() {
        if (requestNewCardCheck()) {
            // Store the current card count before making the request
            Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
            int currentCardCount = currentPlayer != null && currentPlayer.developmentCards() != null
                ? currentPlayer.developmentCards().size() : 0;

            subscriber.subscribe(
                this.pioneersService.developCard(
                    this.activeGameCache.getGameId(),
                    NEW.getType()
                ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                    move -> {
                        log.info("AGS", "Development card requested successfully: {}", move);

                        // Schedule a check for the new card after a short delay to allow player data to update
                        javafx.application.Platform.runLater(
                            () -> checkForNewDevelopmentCard(currentCardCount));
                    },
                    throwable -> log.error("AGS", "Error requesting development card: {}",
                        throwable)
                )
            );
        }
    }

    /**
     * Checks if a new development card was added and emits the appropriate event
     */
    private void checkForNewDevelopmentCard(int previousCardCount) {
        Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
        if (currentPlayer != null && currentPlayer.developmentCards() != null) {
            int newCardCount = currentPlayer.developmentCards().size();

            log.info("AGS", "Checking for new dev card - Previous: {}, Current: {}",
                previousCardCount, newCardCount);

            if (newCardCount > previousCardCount) {
                // A new card was added, get the most recently added card
                // Since the list grows, the new card should be at the end
                DevelopmentCard newCard = currentPlayer.developmentCards().get(newCardCount - 1);

                // Emit event with the card type
                EventUtil eventUtil = new EventUtil("dev-card-purchased", "cardType",
                    newCard.type());
                eventDispatcher.emit(eventUtil.getEvent());

                log.info("AGS", "New development card purchased: {}", newCard.type());
            } else if (newCardCount == previousCardCount) {
                // Card count didn't change yet, try again after a longer delay
                log.info("AGS", "Card count unchanged, retrying after delay...");
                javafx.application.Platform.runLater(() -> {
                    try {
                        Thread.sleep(100); // Wait a bit longer
                        checkForNewDevelopmentCardRetry(previousCardCount, 0);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
        } else {
            log.warn("AGS",
                "Current player or development cards is null when checking for new card");
        }
    }

    /**
     * Retry mechanism for detecting new development cards
     */
    private void checkForNewDevelopmentCardRetry(int previousCardCount, int retryCount) {
        if (retryCount >= 5) { // Max 5 retries
            log.warn("AGS", "Failed to detect new development card after {} retries", retryCount);
            // Emit fallback event without card type
            EventUtil eventUtil = new EventUtil("dev-card-purchased");
            eventDispatcher.emit(eventUtil.getEvent());
            return;
        }

        Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
        if (currentPlayer != null && currentPlayer.developmentCards() != null) {
            int newCardCount = currentPlayer.developmentCards().size();

            log.info("AGS", "Retry {} - Previous: {}, Current: {}",
                retryCount, previousCardCount, newCardCount);

            if (newCardCount > previousCardCount) {
                // Found the new card
                DevelopmentCard newCard = currentPlayer.developmentCards().get(newCardCount - 1);
                EventUtil eventUtil = new EventUtil("dev-card-purchased", "cardType",
                    newCard.type());
                eventDispatcher.emit(eventUtil.getEvent());
                log.info("AGS", "New development card found on retry {}: {}", retryCount,
                    newCard.type());
            } else {
                // Try again after another delay
                javafx.application.Platform.runLater(() -> {
                    try {
                        Thread.sleep(200); // Longer delay each retry
                        checkForNewDevelopmentCardRetry(previousCardCount, retryCount + 1);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                });
            }
        }
    }

    /**
     * Sends a monopoly development card action to the server. This method makes two API calls: 1.
     * Initiates the monopoly card action 2. Sends the selected resource type to take from all other
     * players
     *
     * @param resource Map containing the single resource type to monopolize
     */
    public void sendMonopoly(
        Map<Resources, Integer> resource
    ) {
        subscriber.subscribe(
            this.pioneersService.developCard(
                this.activeGameCache.getGameId(),
                MONOPOLY.getType()
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Monopoly send init requested successfully: {}", move),
                throwable -> log.error("AGS", "Error send init monopoly card: {}", throwable)
            )
        );

        subscriber.subscribe(
            this.pioneersService.developCardResources(
                this.activeGameCache.getGameId(),
                MONOPOLY.getType(),
                resource
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Monopoly send  successfully: {}", move),
                throwable -> log.error("AGS", "Error send monopoly card: {}", throwable)
            )
        );
    }

    /**
     * Sends a year of plenty development card action to the server. This method makes two API
     * calls: 1. Initiates the year of plenty card action 2. Sends the two selected resources to
     * receive from the bank
     *
     * @param resources Map containing the two resources to receive (can be the same resource
     *                  twice)
     */
    public void sendYearOfPlenty(
        Map<Resources, Integer> resources
    ) {
        subscriber.subscribe(
            this.pioneersService.developCard(
                this.activeGameCache.getGameId(),
                YEAR_OF_PLENTY.getType()
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Year of Plenty send init requested successfully: {}",
                    move),
                throwable -> log.error("AGS", "Error send init year of plenty card: {}", throwable)
            )
        );

        subscriber.subscribe(
            this.pioneersService.developCardResources(
                this.activeGameCache.getGameId(),
                YEAR_OF_PLENTY.getType(),
                resources
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Year of Plenty send successfully: {}", move),
                throwable -> log.error("AGS", "Error send year of plenty card: {}", throwable)
            )
        );
    }

    /**
     * Sends a knight development card action to the server. This activates the knight card,
     * allowing the player to: 1. Move the robber to a new hex 2. Steal a resource from a player
     * adjacent to the new robber position
     */
    public void sendKnight() {
        subscriber.subscribe(
            this.pioneersService.developCard(
                this.activeGameCache.getGameId(),
                KNIGHT.getType()
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Knight card requested successfully: {}", move),
                throwable -> log.error("AGS", "Error requesting knight card: {}", throwable)
            )
        );
    }

    /**
     * Sends a road building development card action to the server. This activates the road building
     * card, allowing the player to: Place 2 new roads on the board without paying resources
     */
    public void sendRoadBuilding() {
        subscriber.subscribe(
            this.pioneersService.developCard(
                this.activeGameCache.getGameId(),
                ROAD_BUILDING.getType()
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("AGS",
                        "Road Building card requested successfully, activating roadPreview: {}",
                        move);
                    EventUtil eventUtil = new EventUtil("build-road");
                    eventDispatcher.emit(eventUtil.getEvent());
                    boardService.activateRoadPreview("build-road", false);
                },
                throwable -> log.error("AGS", "Error requesting road building card: {}", throwable)
            )
        );
    }

    /**
     * Calculates the total number of development cards available in the game based on player count.
     * Formula: - knight: 14 + 6 × multiplier - victory-point: 5 + 0 × multiplier - road-building: 2
     * + 1 × multiplier - monopoly: 2 + 1 × multiplier - year-of-plenty: 2 + 1 × multiplier Where
     * multiplier = ceil((players - 4) / 2) if players > 4 otherwise 0.
     *
     * @param playerCount The number of players in the game
     * @return The total number of development cards available
     */
    public int calculateTotalDevCards(int playerCount) {
        int multiplier = playerCount > 4 ? (int) Math.ceil((playerCount - 4) / 2.0) : 0;

        int knights = 14 + 6 * multiplier;
        int victoryPoints = 5 + 0 * multiplier;
        int roadBuilding = 2 + 1 * multiplier;
        int monopoly = 2 + 1 * multiplier;
        int yearOfPlenty = 2 + 1 * multiplier;

        return knights + victoryPoints + roadBuilding + monopoly + yearOfPlenty;
    }

    /**
     * Calculates the number of development cards remaining in the deck. This is the total cards
     * minus the cards held by all players.
     *
     * @return The number of development cards remaining
     */
    public int calculateRemainingDevCards() {
        int playerCount = activeGameCache.getPlayers().size();
        int totalCards = calculateTotalDevCards(playerCount);

        int cardsInHands = 0;
        for (Player player : activeGameCache.getPlayers()) {
            if (player.developmentCards() != null) {
                cardsInHands += player.developmentCards().size();
            }
        }

        return totalCards - cardsInHands;
    }

}
