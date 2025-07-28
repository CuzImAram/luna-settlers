package de.uniks.stp25.settletp.services;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.Map;

/**
 * Handles all trading operations including player trades and bank trades
 */
@Singleton
public class TradingManager {

    private static final AppLogger log = AppLogger.of(TradingManager.class);

    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    PioneersService pioneersService;
    @Inject
    Subscriber subscriber;

    @Inject
    public TradingManager() {
    }

    /**
     * Sends a move to the server to make an offer to all Players.
     *
     * @param resources A map of resources being offered, where keys are Resources and values are
     *                  the amounts.
     */
    public void startTrade(
        Map<Resources, Integer> resources,
        Runnable onSuccess,
        Runnable onFailure
    ) {
        subscriber.subscribe(
            pioneersService.getPlayers(activeGameCache.getGameId())
                .observeOn(FulibFxApp.FX_SCHEDULER)
                .subscribe(
                    players -> {
                        activeGameCache.getPlayers().clear();
                        activeGameCache.getPlayers().addAll(players);
                    },
                    throwable -> {
                        log.error("TM", "Error fetching players for trade: {}", throwable);
                        if (onFailure != null) {
                            onFailure.run();
                        }
                    }
                )
        );
        subscriber.subscribe(
            pioneersService.trade(
                activeGameCache.getGameId(),
                "build",
                resources,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("TM", "Global offer made successfully as Origin: {}", move);
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                },
                throwable -> {
                    log.error("TM", "Error making offer: {}", throwable);
                    if (onFailure != null) {
                        onFailure.run();
                    }
                }
            )
        );
    }

    /**
     * Sends a move to the server to make an offer to the bank with the fixed partner ID
     * `684072366f72202b72406465`.
     *
     * @param resources A map of resources being offered, where keys are Resources and values are
     *                  the amounts.
     */
    public void bankTrade(
        Map<Resources, Integer> resources,
        Runnable onSuccess,
        Runnable onFailure
    ) {
        subscriber.subscribe(
            pioneersService.trade(
                activeGameCache.getGameId(),
                "build",
                resources,
                "684072366f72202b72406465"
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> {
                    log.info("TM", "Bank trade made successfully: {}", move);
                    if (onSuccess != null) {
                        onSuccess.run();
                    }
                },
                throwable -> {
                    log.error("TM", "Error making bank trade: {}", throwable);
                    if (onFailure != null) {
                        onFailure.run();
                    }
                }
            )
        );
    }

    /**
     * A bank trade is valid if one resource is selected according to its trade ratio. Incoming
     * resources are positive, outgoing resources negative integers. Only one incoming resource is
     * allowed, and 2, 3 or 4 outgoing.
     */
    public boolean evaluateBankTradeValid(Map<Resources, Integer> resources) {
        Resources negativeResource = null;
        for (Map.Entry<Resources, Integer> entry : resources.entrySet()) {
            int value = entry.getValue();
            if (value < 0) {
                if (negativeResource != null) {
                    return false; // More than one negative resource
                }
                negativeResource = entry.getKey();
            }
        }

        if (negativeResource == null) {
            return false; // No negative resource at all
        }

        int ratio = activeGameCache.getTradeRatios().getOrDefault(negativeResource, 4);

        if (Math.abs(resources.get(negativeResource)) != ratio) {
            return false; // Does not match trade ratio
        }

        int positives = 0;
        for (Map.Entry<Resources, Integer> entry : resources.entrySet()) {
            if (entry.getValue() > 0) {
                if (entry.getValue() != 1) {
                    return false; // Incoming amount must be exactly 1
                }
                positives++;
            }
        }

        return positives == 1;
    }

    /**
     * Determines a valid player trade depending on whether the offer is semantically valid. An
     * offer is *invalid* (button disabled) when it is empty, purely negative (gift) or purely
     * positive (begging for a gift).  Mixed positive/negative offers unlock the button.
     */
    public boolean evaluatePlayerTradeValid(Map<Resources, Integer> map) {
        boolean empty = map.values().stream().allMatch(v -> v == 0);
        boolean allNeg = map.values().stream().allMatch(v -> v <= 0) && map.values().stream()
            .anyMatch(v -> v < 0);
        boolean allPos = map.values().stream().allMatch(v -> v >= 0) && map.values().stream()
            .anyMatch(v -> v > 0);
        return !(empty || allNeg || allPos);
    }

    /**
     * Sends a move to the server to counter trade from the origin player with the specified partner
     * and resources.
     *
     * @param resources A map of resources being offered, where keys are Resources and values are
     *                  the amounts.
     */
    public void counterTradeFromOrigin(
        Map<Resources, Integer> resources
    ) {
        subscriber.subscribe(
            pioneersService.trade(
                activeGameCache.getGameId(),
                "offer",
                resources,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("TM", "Trade send successfully: {}", move),
                throwable -> log.error("TM", "Error accepting trade: {}", throwable)
            )
        );
    }

    /**
     * Declines a trade offer as the trade partner.
     */
    public void declineTradeAsPartner() {
        log.info("TM", "Declining trade offer as Trade Partner");
        subscriber.subscribe(
            pioneersService.trade(
                activeGameCache.getGameId(),
                "offer",
                null,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("TM", "Trade declined successfully as Trade Partner: {}", move),
                throwable -> log.error("TM", "Error declining trade as Trade Partner: {}",
                    throwable)
            )
        );
    }

    /**
     * Cancels a trade offer as the origin player.
     */
    public void cancelTradeAsOrigin() {
        log.info("TM", "Canceling trade offer as Origin");
        subscriber.subscribe(
            pioneersService.trade(
                activeGameCache.getGameId(),
                "accept",
                null,
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("TM", "Trade canceled successfully as Origin: {}", move),
                throwable -> log.error("TM", "Error canceling trade as Origin: {}", throwable)
            )
        );
    }

    /**
     * Accepts an offer from a partner player.
     *
     * @param partner The ID of the partner player whose offer is being accepted. the amounts.
     */
    public void acceptOfferAsOrigin(
        Player partner
    ) {
        subscriber.subscribe(
            pioneersService.trade(
                activeGameCache.getGameId(),
                "accept",
                null,
                partner.userId()
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("TM", "Offer accepted successfully as Origin: {}", move),
                throwable -> log.error("TM", "Error accepting offer: {}", throwable)
            )
        );
    }

    /**
     * Accepts the current trade offer as a trade partner, inverting the resources offered. This
     * method is used when the player is the trade partner and wants to accept the offer.
     */
    public void acceptOfferAsTradePartner() {
        subscriber.subscribe(
            pioneersService.trade(
                activeGameCache.getGameId(),
                "offer",
                Resources.invert(activeGameCache.getCurrentTradeOffer()), //invert the offer
                null
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("TM", "Offer accepted successfully as Tradepartner: {}", move),
                throwable -> log.error("TM", "Error accepting offer: {}", throwable)
            )
        );
    }
}
