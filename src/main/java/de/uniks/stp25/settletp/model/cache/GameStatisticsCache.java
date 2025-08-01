package de.uniks.stp25.settletp.model.cache;

import static de.uniks.stp25.settletp.model.enums.Resources.UNKNOWN;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Arrays;
import java.util.HashMap;
import javax.inject.Inject;
import javax.inject.Singleton;

/**
 * Manages game statistics including resource tracking, dice rolls, and development cards.
 */
@Singleton
public class GameStatisticsCache {

    private static final AppLogger logger = AppLogger.of(GameStatisticsCache.class);

    // Statistics data
    public static final java.util.Map<Resources, Integer> resourcesReceived = new HashMap<>();
    public static final java.util.Map<Resources, Integer> resourcesSpent = new HashMap<>();
    public static final java.util.Map<Integer, Integer> diceValuesRolled = new HashMap<>();
    public static int robbersMoved;
    public static int rounds;
    public static int developmentCardsPlayed;
    public static int victoryCardCount;

    @Inject
    public GameStatisticsCache() {
    }

    /**
     * Initializes all statistics to their default values.
     */
    public void initStats() {
        rounds = 0;
        robbersMoved = 0;
        developmentCardsPlayed = 0;
        victoryCardCount = 0;

        Arrays.stream(Resources.values()).distinct()
            .filter(r -> !r.equals(UNKNOWN))
            .forEach(r -> {
                resourcesSpent.put(r, 0);
                resourcesReceived.put(r, 0);
            });

        for (int i = 2; i <= 12; i++) {
            diceValuesRolled.put(i, 0);
        }

        logger.info("STATS", "Initialized game statistics");
    }

    /**
     * Updates resource statistics when a player's resources change.
     */
    public void updateResourceStatistics(Player oldPlayer, Player newPlayer) {
        if (oldPlayer == null || newPlayer == null) {
            return;
        }

        resourcesReceived.replaceAll((key, originalValue) ->
            originalValue + Math.max(
                newPlayer.resources().getOrDefault(key, 0) - oldPlayer.resources()
                    .getOrDefault(key, 0),
                0)
        );

        resourcesSpent.replaceAll((key, originalValue) ->
            originalValue + Math.max(
                oldPlayer.resources().getOrDefault(key, 0) - newPlayer.resources()
                    .getOrDefault(key, 0),
                0)
        );
    }

    /**
     * Records a die roll in the statistics.
     */
    public void recordDiceRoll(int roll) {
        diceValuesRolled.compute(roll, (k, v) -> v == null ? 1 : v + 1);
        logger.debug("STATS", "Recorded dice roll: {}", roll);
    }

    /**
     * Increments the development cards played counter.
     */
    public void incrementDevelopmentCardsPlayed() {
        developmentCardsPlayed++;
        logger.debug("STATS", "Development cards played: {}", developmentCardsPlayed);
    }

    /**
     * Updates the victory card count for the current player.
     */
    public void updateVictoryCardCount(Player currentPlayer) {
        if (currentPlayer == null || currentPlayer.developmentCards() == null) {
            victoryCardCount = 0;
            return;
        }

        int count = 0;
        for (var devCard : currentPlayer.developmentCards()) {
            if ("victory-point".equals(devCard.type())) {
                count++;
            }
        }

        victoryCardCount = count;
        logger.debug("STATS", "Victory card count updated: {}", victoryCardCount);
    }

    /**
     * Increments the robbers moved counter.
     */
    public void incrementRobbersMoved() {
        robbersMoved++;
        logger.debug("STATS", "Robbers moved: {}", robbersMoved);
    }

    /**
     * Increments the rounds counter.
     */
    public void incrementRounds() {
        rounds++;
        logger.debug("STATS", "Rounds: {}", rounds);
    }
}
