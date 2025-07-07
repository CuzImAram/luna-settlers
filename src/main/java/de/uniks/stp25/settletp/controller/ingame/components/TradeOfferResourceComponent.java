package de.uniks.stp25.settletp.controller.ingame.components;

import static de.uniks.stp25.settletp.util.ControllerUtil.updateResourceCountLabel;

import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleIntegerProperty;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.collections.ObservableMap;
import javafx.collections.MapChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.beans.value.ChangeListener;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "TradeOfferResourceComponent.fxml")
public class TradeOfferResourceComponent extends VBox {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(TradeOfferResourceComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public Label ratioLabel;
    @FXML
    public Button addButton;
    @FXML
    public Button subtractButton;
    @FXML
    public ImageView resourceImage;
    @FXML
    public Label resourceCountLabel;
    @FXML
    public StackPane resourcePane;

    /* __________ Injects __________ */
    @Inject
    public App app;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public ActiveGameService activeGameService;

    /* __________ Params __________ */
    @Param("resource")
    Resources resource;
    @Param("player")
    Player player;
    @Param(value = "initialCount")
    Integer initialCount;
    @Param(value = "showRatio")
    Boolean showRatio;
    @Param("parentComponent")
    TradeOfferFromOriginComponent tradeOfferFromOriginComponent;

    /* __________ Vars __________ */
    // Tracks how many resources are offered (-) or requested (+)
    private int resourceCount = 0;
    private final IntegerProperty resourceCountProperty = new SimpleIntegerProperty(0);
    // Listener reference for cleanup
    private MapChangeListener<Resources, Integer> tradeRatioListener;
    // Listener for current-player changes to update button state
    private ChangeListener<Player> currentPlayerListener;

    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public TradeOfferResourceComponent() {
    }

    /* __________ Methods __________ */

    /**
     * Called automatically when the component is initialized. Currently empty but reserved for
     * setup logic.
     */
    @OnInit
    public void init() {

    }

    /**
     * Called every time this component is rendered. Updates the image, initializes the counter and
     * ratio label, and registers the ratio listener.
     */
    @OnRender(1)
    public void render() {
        if (initialCount != null) {
            this.resourceCount = initialCount;
        }

        resourceImage.setImage(Resources.textureFor(resource));
        initResourceCounter();
        initRatioLabel();
        setTradeRatioListener();
        setPlayerListener();
    }

    /**
     * Initializes the resource counter display and sets up the add and subtract button actions.
     */
    private void initResourceCounter() {
        // initialize label
        updateResourceCountLabel(this.resourceCountLabel, resourceCount);
        // configure button actions
        addButton.setOnAction(e -> {
            resourceCount++;
            resourceCountProperty.set(resourceCount);
            updateResourceCountLabel(this.resourceCountLabel, resourceCount);
            updateSubtractButtonState();
            if (tradeOfferFromOriginComponent != null) {
                tradeOfferFromOriginComponent.updateButtonStates();
            }
        });
        subtractButton.setOnAction(e -> {
            resourceCount--;
            resourceCountProperty.set(resourceCount);
            updateResourceCountLabel(this.resourceCountLabel, resourceCount);
            updateSubtractButtonState();
            if (tradeOfferFromOriginComponent != null) {
                tradeOfferFromOriginComponent.updateButtonStates();
            }
        });
        resourcePane.setOnScroll(e -> {
            if (e.getDeltaY() > 0) {
                if (!addButton.isDisable()) {
                    resourceCount++;
                    updateResourceCountLabel(this.resourceCountLabel, resourceCount);
                    updateSubtractButtonState();
                    if (tradeOfferFromOriginComponent != null) {
                        tradeOfferFromOriginComponent.updateButtonStates();
                    }
                }
            } else if (e.getDeltaY() < 0) {
                if (!subtractButton.isDisable()) {
                    resourceCount--;
                    updateResourceCountLabel(this.resourceCountLabel, resourceCount);
                    updateSubtractButtonState();
                    if (tradeOfferFromOriginComponent != null) {
                        tradeOfferFromOriginComponent.updateButtonStates();
                    }
                }
            }
            e.consume();
        });
    }

    /**
     * Initializes the ratio label with the player's trade ratio for this resource.
     */
    private void initRatioLabel() {
        if (showRatio != null) {
            ratioLabel.setVisible(showRatio);
        } else {
            ratioLabel.setVisible(true); // Default to true
        }

        if (!ratioLabel.isVisible()) {
            return;
        }

        ObservableMap<Resources, Integer> tradeRatios = activeGameCache.getTradeRatios();
        int ratio = tradeRatios.getOrDefault(resource, 0);
        ratioLabel.setText(ratio + ":1");
    }

    /**
     * Registers a listener to update the ratio label when trade ratios change.
     */
    private void setTradeRatioListener() {
        // prepare and register listener for this resource
        tradeRatioListener = change -> {
            if (change.getKey().equals(resource)) {
                initRatioLabel();
            }
        };
        activeGameCache.getTradeRatios().addListener(tradeRatioListener);
    }

    /**
     * Registers a listener to update subtract button based on the player resource map.
     */
    private void setPlayerListener() {
        // Listen for current-player changes so we can update subtract button
        currentPlayerListener = (obs, oldPlayer,
            newPlayer) -> updateSubtractButtonState();
        activeGameCache.getCurrentPlayerProperty().addListener(currentPlayerListener);
        // Initialize button state
        updateSubtractButtonState();
    }

    /**
     * Updates the subtract button disabled state based on available resources and current offer.
     */
    private void updateSubtractButtonState() {
        if (subtractButton == null) {
            return;
        }
        // Guard for null current player
        Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
        if (currentPlayer == null) {
            subtractButton.setDisable(true);
            return;
        }
        int available = currentPlayer.resources().getOrDefault(resource, 0);
        if (resourceCount > 0) {
            subtractButton.setDisable(false);
        } else {
            subtractButton.setDisable(Math.abs(resourceCount) >= available);
        }
    }

    /**
     * Cleans up by removing the trade ratio listener to prevent leaks.
     */
    @OnDestroy
    public void destroy() {
        // remove trade ratio listener to prevent memory leaks
        if (tradeRatioListener != null) {
            activeGameCache.getTradeRatios().removeListener(tradeRatioListener);
        }
        if (currentPlayerListener != null) {
            activeGameCache.getCurrentPlayerProperty().removeListener(currentPlayerListener);
        }
    }

    public Resources getResource() {
        return resource;
    }

    public int getResourceCount() {
        return resourceCount;
    }

    public void setResourceCount(int count) {
        this.resourceCount = count;
        updateResourceCountLabel(this.resourceCountLabel, resourceCount);
    }

    public Button getAddButton() {
        return addButton;
    }

    public Button getSubtractButton() {
        return subtractButton;
    }

    public IntegerProperty resourceCountProperty() {
        return resourceCountProperty;
    }
}
