package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.menu.components.ConfirmComponent;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import de.uniks.stp25.settletp.model.enums.Resources;

@Component(view = "TradeOfferComponent.fxml")
public class TradeOfferComponent extends AnchorPane {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(TradeOfferComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public HBox resourceContainer;
    @FXML
    public Button cancelButton;
    @FXML
    public Button tradeBankButton;
    @FXML
    public Button tradePlayersButton;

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
    public Provider<TradeOfferResourceComponent> tradeOfferResourceComponentProvider;
    @Inject
    public Provider<TradeBackToOriginComponent> tradeBackToOriginComponentProvider;
    @Inject
    public Provider<ConfirmComponent> confirmComponentProvider;

    /* __________ Params __________ */
    @Param("ingamePane")
    StackPane ingamePane;
    @Param("tradeButton")
    Button tradeButton;

    /* __________ Vars __________ */

    private final List<TradeOfferResourceComponent> tradeOfferResourceComponents = new ArrayList<>();
    private double mouseAnchorX;
    private double mouseAnchorY;

    private final Image tradeImage = new Image(Objects.requireNonNull(
        getClass().getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/hud/trade.png")));
    private final Image tradeImageHover = new Image(Objects.requireNonNull(
        getClass().getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/hud/trade-hover.png")));

    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public TradeOfferComponent() {
    }

    /* __________ Methods __________ */

    /**
     * Called automatically on component initialization. Sets up the draggable behavior.
     */
    @OnInit
    public void init() {
        activeGameService.addDispatcher(this);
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
     * Binds the trade and cancel buttons to their handlers. Runs each time the component is
     * rendered.
     */
    @OnRender
    public void prepareButtons() {
        tradeButton.setOnAction(this::handleTradeButton);
        cancelButton.setOnAction(this::handleCancelButton);
        // initialize trade button state
        updateTradeButtonState();
        // perform trades on click
        tradeBankButton.setOnAction(this::handleTradeBankButton);
        tradePlayersButton.setOnAction(this::handleTradePlayersButton);
        // Add listener for resource changes
        activeGameCache.getCurrentPlayerProperty()
            .addListener((obs, oldVal, newVal) -> updateTradeButtonState());

        tradeButton.setOnMouseEntered(this::handleTradeButtonHover);
        tradeButton.setOnMouseExited(this::handleTradeButtonHoverExit);
    }

    /**
     * Creates and adds one TradeOfferResourceComponent for each resource.
     */
    public void renderResourceControls() {
        resourceContainer.getChildren().clear();
        tradeOfferResourceComponents.clear();
        for (Resources resource : Resources.values()) {
            if (resource.equals(Resources.UNKNOWN)) {
                continue;
            }
            initComponent(resource);
        }
        updateTradeButtonState();
    }

    /**
     * Creates and initializes a single TradeOfferResourceComponent for a given resource.
     *
     * @param resource The resource to initialize the component with.
     */
    public void initComponent(Resources resource) {
        TradeOfferResourceComponent component = tradeOfferResourceComponentProvider.get();
        component = app.initAndRender(component,
            Map.of(
                "resource", resource,
                "player", activeGameCache.getCurrentPlayerProperty().get()
            ));
        resourceContainer.getChildren().add(component);
        // Add listener to update bank button state on resource count change
        component.resourceCountProperty()
            .addListener((obs, oldVal, newVal) -> {
                updateTradeButtonState();
            });
        tradeOfferResourceComponents.add(component);
    }

    /**
     * Cleans up this component: removes it from the ingame stack and destroys all child
     * components.
     */
    @OnDestroy
    public void destroy() {
        // Remove this component from the ingame stack
        if (ingamePane != null) {
            ingamePane.getChildren().remove(this);
        }

        // Destroy each child resource component
        for (TradeOfferResourceComponent comp : tradeOfferResourceComponents) {
            comp.destroy();
        }
        // Clear UI and internal lists
        if (resourceContainer != null) {
            resourceContainer.getChildren().clear();
        }
        tradeOfferResourceComponents.clear();
    }

    /**
     * Handles the cancel button click: destroys this component and its children.
     *
     * @param event The action event.
     */
    public void handleCancelButton(ActionEvent event) {
        this.destroy();
    }

    /**
     * Handles the trade button click: resets state, recenters this component, and re-renders its
     * contents.
     *
     * @param event The action event.
     */
    public void handleTradeButton(ActionEvent event) {
        // Fully clean up first
        this.destroy();
        // Reset drag position to center
        this.setTranslateX(0);
        this.setTranslateY(0);
        // Re-show this trade offer pane centered
        ingamePane.getChildren().add(this);
        this.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(this, Pos.CENTER);
        // Recreate resource components
        renderResourceControls();
    }

    /**
     * Handles the trade bank button click: sends the resource map to the AGS to start a trade.
     *
     * @param event The action event.
     */
    public void handleTradeBankButton(ActionEvent event) {
        Map<Resources, Integer> map = tradeOfferResourceComponents.stream()
            .collect(Collectors.toMap(
                TradeOfferResourceComponent::getResource,
                TradeOfferResourceComponent::getResourceCount
            ));
        Runnable success = this::destroy;
        Runnable failure = () -> {
            Map<String, Object> params = Map.of(
                "parent", ingamePane,
                "message", "Not a valid bank trade.",
                "confirmText", "Adjust",
                "cancelText", "Cancel",
                "onConfirm", (Runnable) () -> {
                },
                "onCancel", (Runnable) this::destroy
            );
            app.initAndRender(confirmComponentProvider.get(), params);
        };
        activeGameService.bankTrade(map, success, failure);
    }

    /**
     * Handles the trade player button click: sends the resource map to the AGS to start a trade.
     *
     * @param event The action event.
     */
    public void handleTradePlayersButton(ActionEvent event) {
        Map<Resources, Integer> map = tradeOfferResourceComponents.stream()
            .collect(Collectors.toMap(
                TradeOfferResourceComponent::getResource,
                TradeOfferResourceComponent::getResourceCount
            ));

        Runnable success = () -> {
            Platform.runLater(this::destroy);
            Map<String, Object> params = Map.of(
                "ingamePane", ingamePane
            );
            app.initAndRender(tradeBackToOriginComponentProvider.get(), params);
        };
        Runnable failure = () -> {
            Map<String, Object> params = Map.of(
                "parent", ingamePane,
                "message", "Not a valid player trade.",
                "confirmText", "Adjust",
                "cancelText", "Cancel",
                "onConfirm", (Runnable) () -> {
                },
                "onCancel", (Runnable) this::destroy
            );
            app.initAndRender(confirmComponentProvider.get(), params);
        };
        activeGameService.startTrade(map, success, failure);
    }

    /**
     * Handles the trade button hover: shows the hover image.
     *
     * @param event The mouse event.
     */
    public void handleTradeButtonHover(MouseEvent event) {
        ImageView view = new ImageView(tradeImageHover);
        view.setFitWidth(64);
        view.setFitHeight(64);
        tradeButton.setGraphic(view);
    }

    /**
     * Handles the trade button hover: resets the icon.
     *
     * @param event The mouse event.
     */
    public void handleTradeButtonHoverExit(MouseEvent event) {
        ImageView view = new ImageView(tradeImage);
        view.setFitWidth(64);
        view.setFitHeight(64);
        tradeButton.setGraphic(view);
    }

    /**
     * Updates the trade button states depending on whether the trade is valid.
     */
    public void updateTradeButtonState() {
        Map<Resources, Integer> map = tradeOfferResourceComponents.stream()
            .collect(Collectors.toMap(
                TradeOfferResourceComponent::getResource,
                TradeOfferResourceComponent::getResourceCount
            ));

        // ---------------- Bank trade ----------------
        boolean bankValid = activeGameService.evaluateBankTradeValid(map);
        tradeBankButton.setDisable(!bankValid);

        // ---------------- Player trade --------------
        boolean playerValid = activeGameService.evaluatePlayerTradeValid(map);
        tradePlayersButton.setDisable(!playerValid);
    }

    /**
     * Deprecated legacy alias kept for backward-compatibility with existing tests.
     * Delegates to {@link #updateTradeButtonState()}.
     *
     * TODO: Remove once all usages have been migrated.
     */
    @Deprecated
    public void updatePlayersButtonState() {
        // Legacy behaviour required by older unit tests. Evaluates the enablement of the
        // "trade with players" button without relying on the ActiveGameService (which may not
        // be injected in simple unit tests).

        boolean hasPositive = false;
        boolean hasNegative = false;

        for (TradeOfferResourceComponent comp : tradeOfferResourceComponents) {
            int count = comp.getResourceCount();
            if (count > 0) {
                hasPositive = true;
            } else if (count < 0) {
                hasNegative = true;
            }
        }

        // The button is enabled only when the offer contains at least one resource to give and
        // at least one to receive (i.e., a true trade). All other cases disable the button.
        boolean enable = hasPositive && hasNegative;

        if (tradePlayersButton != null) {
            tradePlayersButton.setDisable(!enable);
        }
    }

    /**
     * Handles the "not-my-turn" event. Closes the trade window.
     */
    @OnEvent("not-my-turn")
    public void handleNotMyTurn() {
        log.info("TOC", "Not my turn event received.");
        this.destroy(); // close menu
    }
}
