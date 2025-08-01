package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.DevCardService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.ControllerUtil;
import javafx.animation.PauseTransition;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;
import javax.inject.Provider;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Component(view = "DevelopmentCardMenuComponent.fxml")
public class DevelopmentCardMenuComponent extends StackPane {

    public static final AppLogger log = AppLogger.of(DevelopmentCardMenuComponent.class);
    @FXML
    public HBox devCardContainer;
    @FXML
    public Button checkBox;
    @FXML
    private StackPane menuStackPane;
    @FXML
    private Button openMenuButton;

    @Inject
    public ActiveGameService activeGameService;
    @Inject
    App app;
    @Inject
    Provider<DevCardComponent> devCardComponentProvider;
    @Inject
    Provider<YearOfPlentyComponent> yearOfPlentyComponentProvider;
    @Inject
    Provider<MonopolyComponent> monopolyComponentProvider;
    @Inject
    DevCardService devCardService;

    @Param("parentOverlay")
    public StackPane parentOverlay;

    private final ObjectProperty<DevCardComponent> selectedComponent = new SimpleObjectProperty<>(
        null);
    private final ObjectProperty<DevCardComponent> hoveredComponent = new SimpleObjectProperty<>(
        null);
    private final Pane overlayPaneDim = new Pane();
    private final EventHandler<MouseEvent> closeMenuHandler = event -> {
        // If the menu is visible and the click was outside of this component
        if (menuStackPane.isVisible() && !this.getBoundsInParent()
            .contains(event.getX(), event.getY())) {
            menuStackPane.setVisible(false);
            openMenuButton.setVisible(true);
            if (selectedComponent.get() != null) {
                selectedComponent.set(null);
            }
        }
    };

    private PauseTransition cardPurchasePopupTimer;
    private DevCardComponent highlightedCardComponent;

    @Inject
    public DevelopmentCardMenuComponent() {
    }

    @OnInit
    public void init() {
        activeGameService.addDispatcher(this);
    }

    @OnRender
    public void render() {
        Tooltip acceptTooltip = new Tooltip("accept");
        acceptTooltip.getStyleClass().add("trade-pane");
        acceptTooltip.setShowDelay(javafx.util.Duration.seconds(0.5));
        checkBox.setTooltip(acceptTooltip);

        openMenuButton.setOnAction(event -> {
            openMenuButton.setVisible(false);
            menuStackPane.setVisible(true);
        });

        // Add checkbox click handler
        checkBox.setOnAction(event -> {
            DevCardComponent selected = selectedComponent.get();
            if (selected != null) {
                if (selected.cardType == DevelopmentCardType.YEAR_OF_PLENTY) {
                    // Add dimmer overlay
                    if (!parentOverlay.getChildren().contains(overlayPaneDim)) {
                        parentOverlay.getChildren().add(overlayPaneDim);
                    }
                    ControllerUtil.dimmer(overlayPaneDim);

                    // Render Year of Plenty component
                    YearOfPlentyComponent yearOfPlentyComponent = yearOfPlentyComponentProvider.get();
                    parentOverlay.getChildren().add(app.initAndRender(yearOfPlentyComponent, Map.of(
                        "parentOverlay", parentOverlay,
                        "dimmerPane", overlayPaneDim
                    )));
                    StackPane.setAlignment(yearOfPlentyComponent, Pos.CENTER);
                } else if (selected.cardType == DevelopmentCardType.MONOPOLY) {
                    // Add dimmer overlay
                    if (!parentOverlay.getChildren().contains(overlayPaneDim)) {
                        parentOverlay.getChildren().add(overlayPaneDim);
                    }
                    ControllerUtil.dimmer(overlayPaneDim);

                    // Render Monopoly component
                    MonopolyComponent monopolyComponent = monopolyComponentProvider.get();
                    parentOverlay.getChildren().add(app.initAndRender(monopolyComponent, Map.of(
                        "parentOverlay", parentOverlay,
                        "dimmerPane", overlayPaneDim
                    )));
                    StackPane.setAlignment(monopolyComponent, Pos.CENTER);
                } else if (selected.cardType == DevelopmentCardType.KNIGHT) {
                    // Send knight card directly to server - no additional UI needed
                    devCardService.sendKnight();
                } else if (selected.cardType == DevelopmentCardType.ROAD_BUILDING) {
                    // Send road building card directly to server - no additional UI needed
                    devCardService.sendRoadBuilding();
                }

                // Close the dev card menu for all cases
                menuStackPane.setVisible(false);
                openMenuButton.setVisible(true);
                selectedComponent.set(null);
            }
        });

    parentOverlay.addEventFilter(MouseEvent.MOUSE_CLICKED, closeMenuHandler);

        parentOverlay.getChildren().add(this);
        StackPane.setAlignment(this, Pos.BOTTOM_LEFT);
        StackPane.setMargin(this, new Insets(0, 0, 10, 10));

        List<DevelopmentCardType> cardTypes = new ArrayList<>(
            Arrays.asList(DevelopmentCardType.values()));
        Collections.reverse(cardTypes);

        for (DevelopmentCardType type : cardTypes) {
            if (type != DevelopmentCardType.UNKNOWN && type != DevelopmentCardType.NEW) {
                DevCardComponent component = devCardComponentProvider.get();
                devCardContainer.getChildren().addFirst(app.initAndRender(component, Map.of(
                    "cardType", type,
                    "selection", selectedComponent,
                    "hovered", hoveredComponent
                )));
            }
        }

        selectedComponent.addListener((obs, oldVal, newVal) -> {
            boolean selected = newVal != null;
            checkBox.setDisable(!selected);
            ((ImageView) checkBox.getGraphic()).setImage(
                DevelopmentCardType.getCheckboxImage(selected));
        });
    }

    /**
     * Shows the card bar popup for 1 second with the purchased card highlighted
     */
    private void showCardPurchasePopup(DevelopmentCardType purchasedCardType) {
        // Stop any existing popup timer
        if (cardPurchasePopupTimer != null) {
            cardPurchasePopupTimer.stop();
        }

        // Find the component for the purchased card type
        highlightedCardComponent = null;
        for (var child : devCardContainer.getChildren()) {
            if (child instanceof DevCardComponent devCardComponent) {
                if (devCardComponent.cardType == purchasedCardType) {
                    highlightedCardComponent = devCardComponent;
                    break;
                }
            }
        }

        // Show the menu and highlight the purchased card
        if (highlightedCardComponent != null) {
            // Force the card to show selected image
            highlightedCardComponent.setSelected(true);

            // Show the menu
            openMenuButton.setVisible(false);
            menuStackPane.setVisible(true);

            // Create timer to hide the popup after 1 second
            cardPurchasePopupTimer = new PauseTransition(Duration.seconds(1.0));
            cardPurchasePopupTimer.setOnFinished(event -> {
                // Hide the menu
                menuStackPane.setVisible(false);
                openMenuButton.setVisible(true);

                // Remove highlight from the card
                if (highlightedCardComponent != null) {
                    highlightedCardComponent.setSelected(false);
                    highlightedCardComponent = null;
                }

                // Clear any selection
                selectedComponent.set(null);
            });
            cardPurchasePopupTimer.play();
        }
    }

    /**
     * Event handler for when a development card is purchased
     */
    @OnEvent("dev-card-purchased")
    public void onDevCardPurchased(Map<String, Object> event) {
        log.info("DCM", "Received dev-card-purchased event: {}", event);

        // Extract the card type from the event
        if (event.containsKey("cardType")) {
            String cardTypeString = (String) event.get("cardType");
            log.info("DCM", "Processing card type: {}", cardTypeString);

            try {
                // Convert the server's card type string to the corresponding enum
                DevelopmentCardType cardType = DevelopmentCardType.convertStringToCardType(cardTypeString);
                if (cardType != null && cardType != DevelopmentCardType.UNKNOWN) {
                    log.info("DCM", "Showing popup for card type: {}", cardType);
                    showCardPurchasePopup(cardType);
                } else {
                    log.error("DCM", "Unknown development card type: " + cardTypeString);
                }
            } catch (Exception e) {
                // Handle any conversion errors
                log.error("DCM", "Error converting card type: " + cardTypeString + ", " + e.getMessage());
            }
        } else {
            log.warn("DCM", "Received dev-card-purchased event without cardType field");
            // Still show a generic popup if no card type is provided
            log.info("DCM", "Showing generic popup without specific card type");
        }
    }

    public void destroy() {
        // Clean up the popup timer
        if (cardPurchasePopupTimer != null) {
            cardPurchasePopupTimer.stop();
            cardPurchasePopupTimer = null;
        }

        parentOverlay.getChildren().remove(this);
        parentOverlay.removeEventFilter(MouseEvent.MOUSE_CLICKED, closeMenuHandler);
    }

    @OnEvent("not-my-turn")
    public void onNotMyTurn() {
        // Disable the menu when it's not the player's turn
        String action = activeGameService.getGameStateLabel().get("action");
        if (action.equals("build") || action.equals("rob") || action.equals("drop")) {
            menuStackPane.setVisible(false);
            openMenuButton.setDisable(true);
            selectedComponent.set(null);
        }
    }

    @OnEvent("build")
    public void onBuild() {
        // Enable the menu when it's the player's turn
        openMenuButton.setDisable(false);
    }

    @OnEvent("build-road")
    public void onBuildRoad() {
        log.info("DCM", "Build road event received - locking dev card menu.");
        // Lock the dev card menu during build-road phase
        menuStackPane.setVisible(false);
        openMenuButton.setDisable(true);
        selectedComponent.set(null);

        // Stop any active popup timer
        if (cardPurchasePopupTimer != null) {
            cardPurchasePopupTimer.stop();
        }
    }

    @OnEvent("rob")
    public void onRob() {
        log.info("DCM", "Rob event received - locking dev card menu.");
        // Lock the dev card menu during rob phase
        menuStackPane.setVisible(false);
        openMenuButton.setDisable(true);
        selectedComponent.set(null);

        // Stop any active popup timer
        if (cardPurchasePopupTimer != null) {
            cardPurchasePopupTimer.stop();
        }
    }
}
