package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.services.*;
import de.uniks.stp25.settletp.services.annotation.*;
import de.uniks.stp25.settletp.util.*;
import java.util.*;
import javafx.beans.property.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javafx.util.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;

@Component(view = "MonopolyComponent.fxml")
public class MonopolyComponent extends StackPane {

    public static final AppLogger log = AppLogger.of(MonopolyComponent.class);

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
    Provider<ResourceSingleButtonComponent> resourceSingleButtonComponentProvider;

    @Param("parentOverlay")
    public StackPane parentOverlay;
    @Param("dimmerPane")
    public Pane dimmerPane;

    private final List<ResourceSingleButtonComponent> resourceComponents = new ArrayList<>();
    private final ObjectProperty<ResourceSingleButtonComponent> selectedComponent = new SimpleObjectProperty<>(
        null);
    private final ObjectProperty<ResourceSingleButtonComponent> hoveredComponent = new SimpleObjectProperty<>(
        null);

    @Inject
    public MonopolyComponent() {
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

        // Initialize accept button as disabled
        acceptButton.setDisable(true);
        updateAcceptButtonImage();

        // Create resource components for all resource types except UNKNOWN
        for (Resources resource : Resources.values()) {
            if (resource != Resources.UNKNOWN) {
                ResourceSingleButtonComponent component = resourceSingleButtonComponentProvider.get();
                resourceComponents.add(component);
                resourceContainer.getChildren().add(app.initAndRender(component, Map.of(
                    "resource", resource,
                    "selection", selectedComponent,
                    "hovered", hoveredComponent
                )));
            }
        }

        // Listen to selection changes to update accept button
        selectedComponent.addListener((obs, oldVal, newVal) -> {
            boolean selected = newVal != null;
            acceptButton.setDisable(!selected);
            updateAcceptButtonImage();
        });

        // Setup accept button action
        acceptButton.setOnAction(event -> {
            ResourceSingleButtonComponent selected = selectedComponent.get();
            if (selected != null) {
                handleMonopolyAction(selected.getResource());
            }
        });
    }

    private void handleMonopolyAction(Resources selectedResource) {
        log.info("Monopoly", "Playing Monopoly card for resource: " + selectedResource);
        devCardService.sendMonopoly(Map.of(selectedResource, 1));

        closeComponent();
    }

    @OnEvent("not-my-turn")
    public void onNotMyTurn() {
        closeComponent();
    }

    @OnDestroy
    public void destroy() {
        activeGameService.removeDispatcher(this);
        resourceComponents.clear();
        selectedComponent.set(null);
        hoveredComponent.set(null);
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
            "/de/uniks/stp25/settletp/assets/devCards/steal_selected.png" :
            "/de/uniks/stp25/settletp/assets/devCards/steal_unselected.png";
        imageView.setImage(new Image(
            Objects.requireNonNull(getClass().getResourceAsStream(imagePath))));
    }
}
