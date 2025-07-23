package de.uniks.stp25.settletp.services;

import static de.uniks.stp25.settletp.model.enums.DevelopmentCardType.*;

import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.rest.PioneersService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.EnumMap;
import java.util.Map;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.controller.Subscriber;

@Singleton
public class DevCardService {

    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public Subscriber subscriber;
    @Inject
    public PioneersService pioneersService;
    AppLogger log = AppLogger.of(DevCardService.class);

    @Inject
    public DevCardService() {
    }

    /**
     * Checks if the current player has enough resources to request a new development card.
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
     * Returns a map of resources that the player is missing to request. If a resource is not
     * missing, it won't be included in the map.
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
     * Requests a new development card from the server if the player has enough resources.
     */
    public void requestNewCard() {
        if (requestNewCardCheck()) {
            subscriber.subscribe(
                this.pioneersService.developCard(
                    this.activeGameCache.getGameId(),
                    "build",
                    NEW.toString()
                ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                    move -> log.info("AGS", "Development card requested successfully: {}", move),
                    throwable -> log.error("AGS", "Error requesting development card: {}",
                        throwable)
                )
            );
        }
    }

    public void sendMonopoly(
        Map<Resources, Integer> resource
    ) {
        subscriber.subscribe(
            this.pioneersService.developCard(
                this.activeGameCache.getGameId(),
                "build",
                MONOPOLY.toString()
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Monopoly send init requested successfully: {}", move),
                throwable -> log.error("AGS", "Error send init monopoly card: {}", throwable)
            )
        );

        subscriber.subscribe(
            this.pioneersService.developCardResources(
                this.activeGameCache.getGameId(),
                MONOPOLY.toString(),
                resource
            ).observeOn(FulibFxApp.FX_SCHEDULER).subscribe(
                move -> log.info("AGS", "Monopoly send  successfully: {}", move),
                throwable -> log.error("AGS", "Error send monopoly card: {}", throwable)
            )
        );
    }



}
