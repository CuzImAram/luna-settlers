package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.ExpectedMove;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarCache;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javafx.animation.PauseTransition;
import javafx.beans.binding.ObjectBinding;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "TradeOfferFromOriginComponent.fxml")
public class TradeOfferFromOriginComponent extends StackPane {

    public static final AppLogger log = AppLogger.of(TradeOfferFromOriginComponent.class);
    private static final Duration AUTODECLINEDELAY = Duration.seconds(1000);
    private final List<TradeOfferResourceComponent> resourceComponents = new ArrayList<>();
    private final CompositeDisposable disposables = new CompositeDisposable();
    private final Duration tooltipDelay = Duration.seconds(0.5);
    @FXML
    public HBox resourceContainer;
    @FXML
    public Button tradeButton;
    @FXML
    public Button reShowOriginButton;
    @FXML
    public Button declineTradeButton;
    @FXML
    public ImageView avatarImage;
    @FXML
    public Label avatarName;
    @FXML
    public HBox avatarAndClockBox;
    @FXML
    public Label errorLabel;

    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public ActiveGameService activeGameService;
    @Inject
    public Provider<TradeOfferResourceComponent> tradeOfferResourceProvider;
    @Inject
    public Provider<TimeDiceComponent> timeDiceComponentProvider;
    @Inject
    App app;
    @Param("parentOverlay")
    StackPane overlayPane;
    @Param("TimeDiceComponent")
    TimeDiceComponent timeDiceComponentOrigin;
    private double mouseAnchorX;
    private double mouseAnchorY;
    private Map<Resources, Integer> originalOffer;
    private Map<Resources, Integer> offerBeforeHover;
    private Tooltip tradeButtonTooltip;
    private PauseTransition autoDeclineTimer;
    private TimeDiceComponent timeDiceComponent;

    /**
     * Dagger-injected constructor.
     */
    @Inject
    public TradeOfferFromOriginComponent() {
    }

    /**
     * Returns the delay before a trade offer is automatically declined.
     *
     * @return The auto-decline delay duration.
     */
    public static Duration getAutoDeclineDelay() {
        return AUTODECLINEDELAY;
    }

    /**
     * Initializes the component, setting up its draggable functionality.
     */
    @OnInit
    public void init() {
        initDraggable();
    }

    /**
     * Makes the trade offer component draggable by handling mouse press and drag events.
     */
    private void initDraggable() {
        this.setOnMousePressed(event -> {
            mouseAnchorX = event.getSceneX() - this.getTranslateX();
            mouseAnchorY = event.getSceneY() - this.getTranslateY();
        });

        this.setOnMouseDragged(event -> {
            this.setTranslateX(event.getSceneX() - mouseAnchorX);
            this.setTranslateY(event.getSceneY() - mouseAnchorY);
        });
    }

    /**
     * Renders the component, populating it with user info, setting up tooltips, displaying the
     * trade offer resources, and starting the auto-decline timer.
     */
    @OnRender
    public void render() {
        // --- Populate User Info ---
        Move lastMove = activeGameCache.getCurrentMove().get();
        if (lastMove != null && "build".equals(lastMove.action())) {
            activeGameCache.getPlayers().stream()
                .filter(p -> p.userId().equals(lastMove.userId()))
                .findFirst()
                .ifPresent(this::updateAvatarAndName);
        }

        // Tooltips
        tradeButtonTooltip = new Tooltip();
        tradeButtonTooltip.getStyleClass().add("trade-pane");
        tradeButtonTooltip.setShowDelay(tooltipDelay);
        tradeButton.setTooltip(tradeButtonTooltip);

        Tooltip resetTooltip = new Tooltip("Recreate the original offer");
        resetTooltip.getStyleClass().add("trade-pane");
        resetTooltip.setShowDelay(tooltipDelay);
        reShowOriginButton.setTooltip(resetTooltip);

        Tooltip declineTooltip = new Tooltip("Decline the trade");
        declineTooltip.getStyleClass().add("trade-pane");
        declineTooltip.setShowDelay(tooltipDelay);
        declineTradeButton.setTooltip(declineTooltip);

        errorLabel.setStyle("-fx-font-size: 10px;");

        resourceContainer.getChildren().clear();
        resourceComponents.clear();

        originalOffer = Resources.invert(activeGameCache.getCurrentTradeOffer());
        if (originalOffer.isEmpty()) {
            log.error("TradeOfferFromOriginComponent","TradeOfferFromOriginComponent initialized without an active trade offer.");
            destroy();
            return;
        }

        for (Resources resource : Resources.values()) {
            if (resource == Resources.UNKNOWN) {
                continue;
            }
            addResourceComponent(resource, originalOffer.getOrDefault(resource, 0));
        }

        //TimeDiceComponent
        timeDiceComponent = timeDiceComponentProvider.get();
        timeDiceComponent.setScaleX(0.7);
        timeDiceComponent.setScaleY(0.7);
        app.initAndRender(timeDiceComponent, Map.of("parentBoxOffer", avatarAndClockBox));

        updateButtonStates();

        tradeButton.setOnAction(event -> onTrade());
        declineTradeButton.setOnAction(event -> onDecline());
        reShowOriginButton.setOnAction(event -> onResetToOriginal());
        reShowOriginButton.setOnMouseEntered(event -> onHoverShowOriginal());
        reShowOriginButton.setOnMouseExited(event -> onHoverExitShowOriginal());

        final ListChangeListener<ExpectedMove> expectedMovesListener = c -> {
            String TradingPartnerUserId = activeGameCache.getTradeOriginUserId().get();
            boolean acceptMoveFound = false;
            while (c.next()) {
                for (ExpectedMove move : c.getList()) {
                    if ("accept".equals(move.action()) && move.players().contains(TradingPartnerUserId)) {
                        acceptMoveFound = true;
                        break;
                    }
                }
                if(acceptMoveFound) break;
            }

            // Check the whole list if no change was detected in the change object
            if (!acceptMoveFound) {
                for (ExpectedMove move : c.getList()) {
                    if ("accept".equals(move.action()) && move.players().contains(TradingPartnerUserId)) {
                        acceptMoveFound = true;
                        break;
                    }
                }
            }

            if (!acceptMoveFound) {
                destroy();
            }
        };

        activeGameCache.getExpectedMoves().addListener(expectedMovesListener);
        disposables.add(
            Disposable.fromAction(() -> activeGameCache.getExpectedMoves().removeListener(expectedMovesListener)));

        overlayPane.getChildren().add(this);
        startAutoDeclineTimer();
    }

    /**
     * Starts a timer that automatically declines the trade offer when it finishes.
     */
    private void startAutoDeclineTimer() {
        Duration durationLeft =
            timeDiceComponentOrigin.getTimeLeftDuration().lessThan(AUTODECLINEDELAY)
                ? timeDiceComponentOrigin.getTimeLeftDuration()
                : AUTODECLINEDELAY;
        autoDeclineTimer = new PauseTransition(durationLeft);
        autoDeclineTimer.setOnFinished(event -> onDecline());
        autoDeclineTimer.play();
    }

    /**
     * Handles the trade action. If the offer is unchanged, it accepts the trade. Otherwise, it
     * sends a counter-offer.
     */
    private void onTrade() {
        Map<Resources, Integer> currentOffer = getCurrentOffer();
        if (currentOffer.equals(originalOffer)) {
            activeGameService.acceptOfferAsTradePartner();
        } else {
            activeGameService.counterTradeFromOrigin(currentOffer);
        }
        destroy();
    }

    /**
     * Handles the decline action, declining the trade offer and closing the component.
     */
    private void onDecline() {
        activeGameService.declineTradeAsPartner();
        destroy();
    }

    /**
     * Resets the trade offer to its original state.
     */
    private void onResetToOriginal() {
        for (TradeOfferResourceComponent component : resourceComponents) {
            component.setResourceCount(originalOffer.getOrDefault(component.getResource(), 0));
        }
        // By setting offerBeforeHover to the original offer, we ensure that when the mouse exits,
        // it doesn't revert to the state before the hover.
        offerBeforeHover = originalOffer;
        updateButtonStates();
    }

    /**
     * Temporarily shows the original offer when the user hovers over the reset button.
     */
    private void onHoverShowOriginal() {
        offerBeforeHover = getCurrentOffer();
        for (TradeOfferResourceComponent component : resourceComponents) {
            component.setResourceCount(originalOffer.getOrDefault(component.getResource(), 0));
        }
    }

    /**
     * Restores the offer to its state before the hover when the user stops hovering over the reset
     * button.
     */
    private void onHoverExitShowOriginal() {
        if (offerBeforeHover != null) {
            for (TradeOfferResourceComponent component : resourceComponents) {
                component.setResourceCount(
                    offerBeforeHover.getOrDefault(component.getResource(), 0));
            }
        }
        updateButtonStates();
    }

    /**
     * Adds a resource component to the trade offer view.
     *
     * @param resource     The resource to add.
     * @param initialCount The initial count of the resource.
     */
    private void addResourceComponent(Resources resource, int initialCount) {
        TradeOfferResourceComponent component = tradeOfferResourceProvider.get();
        component = app.initAndRender(
            component,
            Map.of(
                "resource", resource,
                "player", activeGameCache.getCurrentPlayerProperty().get(),
                "initialCount", initialCount,
                "showRatio", false,
                "parentComponent", this
            )
        );
        resourceContainer.getChildren().add(component);
        resourceComponents.add(component);
    }

    /**
     * Updates the avatar and name of the player who made the offer.
     *
     * @param player The player who made the offer.
     */
    private void updateAvatarAndName(Player player) {
        User user = activeGameCache.getUsers().get(player.userId());
        if (user != null) {
            avatarName.setText(user.name());
            if (user.avatar() != null) {
                try {
                    avatarImage.setImage(AvatarCache.get(user.avatar(), 64, 64)); // true for background loading
                } catch (Exception e) {
                    log.error("TradeOfferFromOriginComponent",
                        "Failed to load avatar image from URL: " + user.avatar());
                    // Keep default avatar
                }
            }
        }
    }

    /**
     * Updates the state of the buttons (e.g., trade, reset) based on the current offer.
     */
    public void updateButtonStates() {
        Map<Resources, Integer> currentOffer = getCurrentOffer();
        boolean offerIsOriginal = currentOffer.equals(originalOffer);

        if (offerIsOriginal) {
            tradeButtonTooltip.setText("Accept the offer");
        } else {
            tradeButtonTooltip.setText("Make a counter offer");
        }

        reShowOriginButton.setDisable(offerIsOriginal);

        if (!playerHasEnoughResources()) {
            tradeButton.setDisable(true);
            errorLabel.setText("You don't have enough resources for this offer.");
            errorLabel.setVisible(true);
            return;
        }

        if (!offerIsOriginal) {
            boolean allZero = currentOffer.values().stream().allMatch(v -> v == 0);
            if (allZero) {
                tradeButton.setDisable(true);
                errorLabel.setText("You can't send an empty counter offer.");
                errorLabel.setVisible(true);
                return;
            }

            boolean hasPositive = currentOffer.values().stream().anyMatch(v -> v > 0);
            boolean hasNegative = currentOffer.values().stream().anyMatch(v -> v < 0);

            if ((hasNegative && !hasPositive)) {
                tradeButton.setDisable(true);
                errorLabel.setText("You can't gift resources.");
                errorLabel.setVisible(true);
                return;
            }

            if ((hasPositive && !hasNegative)) {
                tradeButton.setDisable(true);
                errorLabel.setText("You can't request a gift.");
                errorLabel.setVisible(true);
                return;
            }
        }

        tradeButton.setDisable(false);
        errorLabel.setVisible(false);
    }

    /**
     * Checks if the current player has enough resources to make the offered trade.
     *
     * @return {@code true} if the player has enough resources, {@code false} otherwise.
     */
    private boolean playerHasEnoughResources() {
        Player player = activeGameCache.getCurrentPlayerProperty().get();
        Map<Resources, Integer> playerResources = player.resources();
        Map<Resources, Integer> currentOffer = getCurrentOffer();

        for (Map.Entry<Resources, Integer> entry : currentOffer.entrySet()) {
            if (entry.getValue() < 0) { // Resource is offered by the player
                if (playerResources.getOrDefault(entry.getKey(), 0) < Math.abs(entry.getValue())) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Gets the current state of the trade offer from the resource components.
     *
     * @return A map representing the current trade offer.
     */
    private Map<Resources, Integer> getCurrentOffer() {
        return resourceComponents.stream()
            .collect(Collectors.toMap(TradeOfferResourceComponent::getResource,
                TradeOfferResourceComponent::getResourceCount));
    }

    /**
     * Cleans up resources when the component is destroyed, stopping timers and disposing of
     * listeners.
     */
    @OnDestroy
    public void destroy() {
        if (autoDeclineTimer != null) {
            autoDeclineTimer.stop();
        }
        if (!disposables.isDisposed()) {
            disposables.dispose();
        }
        for (TradeOfferResourceComponent comp : resourceComponents) {
            comp.destroy();
        }
        if (timeDiceComponent != null) {
            timeDiceComponent.destroy();
        }
        overlayPane.getChildren().remove(this);
    }
}
