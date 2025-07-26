package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.EventDispatcher;
import de.uniks.stp25.settletp.util.EventUtil;
import io.reactivex.rxjava3.disposables.CompositeDisposable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javafx.animation.PauseTransition;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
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

@Component(view = "DiscardComponent.fxml")
public class DiscardComponent extends StackPane implements ResourceSelectionParent {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(DiscardComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public HBox resourceContainer;
    @FXML
    public Button discardButton;
    @FXML
    public Button randomShuffleButton;
    @FXML
    public Label discardResourcesLabel;

    /* __________ Injects __________ */
    @Inject
    App app;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public ActiveGameService activeGameService;
    @Inject
    public Provider<DiscardResourceComponent> discardResourceProvider;
    @Inject
    public EventDispatcher eventDispatcher;

    /* __________ Params __________ */
    @Param("parentOverlay")
    StackPane overlayPane;

    /* __________ Vars __________ */
    private final List<DiscardResourceComponent> resourceComponents = new ArrayList<>();
    private int resourcesToDiscardCount;
    private final CompositeDisposable disposables = new CompositeDisposable();
    private double mouseAnchorX;
    private double mouseAnchorY;

    /* __________ Constructor __________ */

    /**
     * Constructs a new DiscardComponent.
     */
    @Inject
    public DiscardComponent() {
    }

    /* __________ Methods __________ */

    /**
     * Called automatically on component initialization. Sets up the draggable behavior.
     */
    @OnInit
    public void init() {
        initDraggable();
    }

    /**
     * Configures mouse press and drag handlers so the component can be moved freely.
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
     * Renders the component, initializing resource components and setting up event handlers.
     */
    @OnRender
    public void render() {
        if (TimeDiceComponent.getClickedButton()) {
            PauseTransition pause = new PauseTransition(
                Duration.millis(TimeDiceComponent.getDiceAnimationCompleteMilli()));
            pause.setOnFinished(event -> renderDiscard());
            pause.play();
        }
        log.info("DiscardResourcesController",
            "DiscardResourcesComponent not rendered TimeDiceComponent.getClickedButton(): {}.",
            TimeDiceComponent.getClickedButton());
    }

    /**
     * Renders the discard resources component, initializing the resource components and setting up
     * the discard button.
     */
    private void renderDiscard() {
        log.info("DiscardResourcesController", "DiscardResourcesComponent rendered.");
        resourceContainer.getChildren().clear();

        Player player = activeGameCache.getCurrentPlayerProperty().get();
        int totalResourceCount = player.resources().values().stream().mapToInt(Integer::intValue)
            .sum();
        resourcesToDiscardCount = totalResourceCount / 2;

        for (Resources resource : Resources.values()) {
            if (resource == Resources.UNKNOWN) {
                continue;
            }
            addResourceComponent(resource, player.resources().getOrDefault(resource, 0));
        }

        updateDiscardButtonState();

        discardButton.setOnAction(event -> onDiscard());
        randomShuffleButton.setOnAction(event -> onRandomShuffle());

        overlayPane.getChildren().add(this);
    }

    /**
     * Handles the random shuffle button click event. It randomly selects resources to be
     * discarded.
     */
    private void onRandomShuffle() {
        // Reset current selection
        for (DiscardResourceComponent component : resourceComponents) {
            component.setCount(0);
        }

        Player player = activeGameCache.getCurrentPlayerProperty().get();
        Map<Resources, Integer> playerResources = new HashMap<>();
        for (Resources resource : Resources.values()) {
            if (resource == Resources.UNKNOWN) {
                continue;
            }
            playerResources.put(resource, player.resources().getOrDefault(resource, 0));
        }

        List<Resources> availableResources = new ArrayList<>();
        playerResources.forEach((res, count) -> {
            for (int i = 0; i < count; i++) {
                availableResources.add(res);
            }
        });

        Random random = new Random();
        for (int i = 0; i < resourcesToDiscardCount; i++) {
            if (availableResources.isEmpty()) {
                break;
            }
            int randomIndex = random.nextInt(availableResources.size());
            Resources randomResource = availableResources.remove(randomIndex);

            for (DiscardResourceComponent component : resourceComponents) {
                if (component.getResource() == randomResource) {
                    component.setCount(component.getCount() + 1);
                    break;
                }
            }
        }
        updateDiscardButtonState();
    }

    /**
     * Handles the discard button click event. It sends the selected resources to be discarded to
     * the server.
     */
    private void onDiscard() {
        Map<Resources, Integer> discardedResources = new HashMap<>();
        for (DiscardResourceComponent component : resourceComponents) {
            if (component.getCount() > 0) {
                discardedResources.put(component.getResource(), component.getCount());
            }
        }

        activeGameService.dropResources(discardedResources);
        log.info("DiscardController", "DiscardResourcesComponent discarded.");
        EventUtil eventUtil = new EventUtil("discard");
        eventDispatcher.emit(eventUtil.getEvent());

        destroy();
    }

    /* __________ Helper __________ */

    /**
     * Creates and adds a DiscardResourceComponent for a specific resource.
     *
     * @param resource  The resource to add.
     * @param maxAmount The maximum amount of the resource that can be discarded.
     */
    private void addResourceComponent(Resources resource, int maxAmount) {
        DiscardResourceComponent component = discardResourceProvider.get();
        component = app.initAndRender(
            component,
            Map.of(
                "resource", resource,
                "maxAmount", maxAmount,
                "parent", this
            )
        );
        resourceContainer.getChildren().add(component);
        resourceComponents.add(component);
    }

    /**
     * Updates the state of the discard button and the discard resources label based on the current
     * selection.
     */
    public void updateDiscardButtonState() {
        int totalDiscarded = getCurrentDiscardedCount();
        discardButton.setDisable(totalDiscarded != resourcesToDiscardCount);
        discardResourcesLabel.setText(
            "Discard Resources (" + totalDiscarded + "/" + resourcesToDiscardCount + ")");
        resourceComponents.forEach(DiscardResourceComponent::updateButtonsVisibility);
    }

    /**
     * Returns the total number of resources currently selected for discarding.
     *
     * @return The total number of discarded resources.
     */
    public int getCurrentDiscardedCount() {
        return resourceComponents.stream().mapToInt(DiscardResourceComponent::getCount).sum();
    }

    /**
     * Returns the total number of resources that need to be discarded.
     *
     * @return The total number of resources to discard.
     */
    public int getResourcesToDiscardCount() {
        return resourcesToDiscardCount;
    }

    /* __________ Destroy __________ */

    /**
     * Called when the component is destroyed. Cleans up resources and removes the component from
     * the overlay.
     */
    @OnDestroy
    public void destroy() {
        log.info("DiscardResourcesController", "DiscardResourcesComponent destroyed.");
        if (!disposables.isDisposed()) {
            disposables.dispose();
        }
        overlayPane.getChildren().remove(this);
    }
}
