package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.services.*;
import de.uniks.stp25.settletp.services.annotation.*;
import de.uniks.stp25.settletp.util.*;
import java.util.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.util.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;

@Component(view = "YearOfPlentyComponent.fxml")
public class YearOfPlentyComponent extends StackPane implements ResourceSelectionParent {

    public static final AppLogger log = AppLogger.of(YearOfPlentyComponent.class);

    @FXML
    public HBox resourceContainer;
    @FXML
    public Button acceptButton;

    @Inject
    App app;
    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    ActiveGameService activeGameService;
    @Inject
    DevCardService devCardService;
    @Inject
    Provider<DiscardResourceComponent> discardResourceComponentProvider;

    @Param("parentOverlay")
    public StackPane parentOverlay;
    @Param("dimmerPane")
    public Pane dimmerPane;

    private final List<DiscardResourceComponent> resourceComponents = new ArrayList<>();
    private final int MAX_RESOURCES_TO_PICK = 2;

    @Inject
    public YearOfPlentyComponent() {
    }

    @OnInit
    public void init() {
        activeGameService.addDispatcher(this);
    }

    @OnRender
    public void render() {
        // Setup accept button tooltip
        Tooltip acceptTooltip = new Tooltip("Accept selection");
        acceptTooltip.getStyleClass().add("trade-pane");
        acceptTooltip.setShowDelay(Duration.seconds(0.5));
        acceptButton.setTooltip(acceptTooltip);

        updateAcceptButtonImage();

        // Create resource components for all resource types except UNKNOWN
        for (Resources resource : Resources.values()) {
            if (resource != Resources.UNKNOWN) {
                DiscardResourceComponent component = discardResourceComponentProvider.get();
                resourceComponents.add(component);
                resourceContainer.getChildren().add(app.initAndRender(component, Map.of(
                    "resource", resource,
                    "maxAmount", MAX_RESOURCES_TO_PICK,
                    "parent", this
                )));
            }
        }

        // Setup accept button action
        acceptButton.setOnAction(event -> {
            if (getCurrentDiscardedCount() == MAX_RESOURCES_TO_PICK) {
                handleYearOfPlentyAction();
            }
        });
    }

    private void handleYearOfPlentyAction() {
        log.info("Year of Plenty", "Playing Year of Plenty card with selected resources");
        // Send the year of plenty action with selected resources
        devCardService.sendYearOfPlenty(getSelectedResources());

        // Remove dimmer and close the component
        closeComponent();
    }

    /**
     * Collects the selected resources from all resource components.
     *
     * @return Map containing only resources with count > 0
     */
    private Map<Resources, Integer> getSelectedResources() {
        Map<Resources, Integer> selectedResources = new EnumMap<>(Resources.class);
        for (DiscardResourceComponent component : resourceComponents) {
            int count = component.getCount();
            if (count > 0) {
                selectedResources.put(component.getResource(), count);
            }
        }
        return selectedResources;
    }

    // Methods expected by DiscardResourceComponent
    public int getCurrentDiscardedCount() {
        return resourceComponents.stream()
            .mapToInt(DiscardResourceComponent::getCount)
            .sum();
    }

    public int getResourcesToDiscardCount() {
        return MAX_RESOURCES_TO_PICK;
    }

    public void updateDiscardButtonState() {
        boolean canAccept = getCurrentDiscardedCount() == MAX_RESOURCES_TO_PICK;
        acceptButton.setDisable(!canAccept);
        updateAcceptButtonImage();

        // Update button visibility for all resource components
        resourceComponents.forEach(DiscardResourceComponent::updateButtonsVisibility);
    }

    @OnEvent("not-my-turn")
    public void onNotMyTurn() {
        closeComponent();
    }

    @OnDestroy
    public void destroy() {
        activeGameService.removeDispatcher(this);
        resourceComponents.clear();
        closeComponent();
    }

    private void closeComponent() {
        if (parentOverlay != null) {
            if (dimmerPane != null) {
                parentOverlay.getChildren().remove(dimmerPane);
            }
            parentOverlay.getChildren().remove(this);
        }
    }

    private void updateAcceptButtonImage() {
        ImageView imageView = (ImageView) acceptButton.getGraphic();
        boolean enabled = !acceptButton.isDisabled();
        String imagePath = enabled ?
            "/de/uniks/stp25/settletp/assets/devCards/checkbox2_selected.png" :
            "/de/uniks/stp25/settletp/assets/devCards/checkbox2_unselected.png";
        imageView.setImage(new Image(
            Objects.requireNonNull(getClass().getResourceAsStream(imagePath))));
    }
}
