package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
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

    @Inject
    App app;
    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public ActiveGameService activeGameService;
    @Inject
    public Provider<TradeOfferResourceComponent> tradeOfferResourceProvider;

    @Param("parentOverlay")
    StackPane overlayPane;

    private final List<TradeOfferResourceComponent> resourceComponents = new ArrayList<>();
    private final CompositeDisposable disposables = new CompositeDisposable();
    private double mouseAnchorX;
    private double mouseAnchorY;
    private Map<Resources, Integer> originalOffer;
    private Map<Resources, Integer> offerBeforeHover;
    private final Duration tooltipDelay = Duration.seconds(0.5);
    private Tooltip tradeButtonTooltip;
    private PauseTransition autoDeclineTimer;
    private static final Duration AUTODECLINEDELAY = Duration.seconds(15);

    @Inject
    public TradeOfferFromOriginComponent() {
    }

    @OnInit
    public void init() {
        initDraggable();
    }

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

    @OnRender
    public void render() {
        // --- Populate User Info ---
        Move lastMove = activeGameCache.getCurrentMove().get();
        if (lastMove != null && "offer".equals(lastMove.action())) {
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

        resourceContainer.getChildren().clear();
        resourceComponents.clear();

        originalOffer = activeGameCache.getCurrentTradeOffer();
        if (originalOffer == null) {
//            log.error("TradeOfferFromOriginComponent","TradeOfferFromOriginComponent initialized without an active trade offer.");
//            destroy();
//            return;
            // TODO  For test: if originalOffer is null, treat all resources as 0 rm later
            originalOffer = Resources.values().length == 0
                ? Map.of()
                : java.util.Arrays.stream(Resources.values())
                    .filter(r -> r != Resources.UNKNOWN)
                    .collect(Collectors.toMap(r -> r, r -> 0));
        }

        for (Resources resource : Resources.values()) {
            if (resource == Resources.UNKNOWN) continue;
            addResourceComponent(resource, originalOffer.getOrDefault(resource, 0));
        }

        updateButtonStates();

        tradeButton.setOnAction(event -> onTrade());
        declineTradeButton.setOnAction(event -> onDecline());
        reShowOriginButton.setOnAction(event -> onResetToOriginal());
        reShowOriginButton.setOnMouseEntered(event -> onHoverShowOriginal());
        reShowOriginButton.setOnMouseExited(event -> onHoverExitShowOriginal());

        overlayPane.getChildren().add(this);
        startAutoDeclineTimer();
    }

    private void startAutoDeclineTimer() {
        autoDeclineTimer = new PauseTransition(AUTODECLINEDELAY);
        autoDeclineTimer.setOnFinished(event -> onDecline());
        autoDeclineTimer.play();
    }

    private void onTrade() {
        Map<Resources, Integer> currentOffer = getCurrentOffer();
        if (currentOffer.equals(originalOffer)) {
            activeGameService.acceptOfferAsTradePartner();
        } else {
            activeGameService.counterTradeFromOrigin(currentOffer);
        }
        destroy();
    }

    private void onDecline() {
        activeGameService.declineTrade();
        destroy();
    }

    private void onResetToOriginal() {
        for (TradeOfferResourceComponent component : resourceComponents) {
            component.setResourceCount(originalOffer.getOrDefault(component.getResource(), 0));
        }
        // By setting offerBeforeHover to the original offer, we ensure that when the mouse exits,
        // it doesn't revert to the state before the hover.
        offerBeforeHover = originalOffer;
        updateButtonStates();
    }

    private void onHoverShowOriginal() {
        offerBeforeHover = getCurrentOffer();
        for (TradeOfferResourceComponent component : resourceComponents) {
            component.setResourceCount(originalOffer.getOrDefault(component.getResource(), 0));
        }
    }

    private void onHoverExitShowOriginal() {
        if (offerBeforeHover != null) {
            for (TradeOfferResourceComponent component : resourceComponents) {
                component.setResourceCount(offerBeforeHover.getOrDefault(component.getResource(), 0));
            }
        }
        updateButtonStates();
    }

    private void addResourceComponent(Resources resource, int initialCount) {
        TradeOfferResourceComponent component = tradeOfferResourceProvider.get();
        component = app.initAndRender(
            component,
            Map.of(
                "resource", resource,
                "player", activeGameCache.getCurrentPlayerProperty().get(),
                "initialCount", initialCount,
                "showRatio", false
            )
        );
        resourceContainer.getChildren().add(component);
        resourceComponents.add(component);
        TradeOfferResourceComponent finalComponent = component;
        component.getAddButton().setOnAction(e -> {
            finalComponent.setResourceCount(finalComponent.getResourceCount() + 1);
            updateButtonStates();
        });
        component.getSubtractButton().setOnAction(e -> {
            finalComponent.setResourceCount(finalComponent.getResourceCount() - 1);
            updateButtonStates();
        });
    }

    private void updateAvatarAndName(Player player) {
        User user = activeGameCache.getUsers().get(player.userId());
        if (user != null) {
            avatarName.setText(user.name());
            if (user.avatar() != null && !user.avatar().isEmpty()) {
                try {
                    avatarImage.setImage(new Image(user.avatar(), true)); // true for background loading
                } catch (Exception e) {
                    log.error("TradeOfferFromOriginComponent","Failed to load avatar image from URL: " + user.avatar());
                    // Keep default avatar
                }
            }
        }
    }

    public void updateButtonStates() {
        boolean offerIsOriginal = getCurrentOffer().equals(originalOffer);
        if (offerIsOriginal) {
            tradeButtonTooltip.setText("Accept the offer");
        } else {
            tradeButtonTooltip.setText("Make a counter offer");
        }
        tradeButton.setDisable(!playerHasEnoughResources());
        reShowOriginButton.setDisable(offerIsOriginal);
    }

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

    private Map<Resources, Integer> getCurrentOffer() {
        return resourceComponents.stream()
            .collect(Collectors.toMap(TradeOfferResourceComponent::getResource, TradeOfferResourceComponent::getResourceCount));
    }

    public static Duration getAutoDeclineDelay() {
        return AUTODECLINEDELAY;
    }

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
        overlayPane.getChildren().remove(this);
    }
}
