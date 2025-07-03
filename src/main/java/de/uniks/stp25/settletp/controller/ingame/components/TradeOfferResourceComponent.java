package de.uniks.stp25.settletp.controller.ingame.components;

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
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.beans.value.ChangeListener;
import javax.inject.Inject;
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

    /* __________ Vars __________ */
    // Tracks how many resources are offered (-) or requested (+)
    private int resourceCount = 0;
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
        updateResourceCountLabel();
        // configure button actions
        addButton.setOnAction(e -> {
            resourceCount++;
            updateResourceCountLabel();
        });
        subtractButton.setOnAction(e -> {
            resourceCount--;
            updateResourceCountLabel();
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
     * Updates the resource count label text and inline color based on current value.
     */
    private void updateResourceCountLabel() {
        // show absolute value
        resourceCountLabel.setText(String.valueOf(Math.abs(resourceCount)));
        // choose a direct color value for inline style
        String color;
        if (resourceCount > 0) {
            color = "rgba(0, 255, 30, 1)"; // green
        } else if (resourceCount < 0) {
            color = "rgba(202, 16, 16, 1)"; // red
        } else {
            color = "white";
        }
        // apply inline style with !important
        resourceCountLabel.setStyle("-fx-text-fill: " + color + " !important;");

        updateAddButtonState();
        updateSubtractButtonState();
    }

    /**
     * Updates the add button disabled state based on available resources and current offer.
     */
    private void updateAddButtonState() {
        if (resourceCount < 0) {
            addButton.setDisable(false);
        } else {
            // Player is requesting resources, so they can always add more to their request.
            addButton.setDisable(false);
        }
    }

    /**
     * Updates the subtract button disabled state based on available resources and current offer.
     */
    private void updateSubtractButtonState() {
        if (resourceCount > 0) {
            // Player is requesting resources, so they can always subtract from their request.
            subtractButton.setDisable(false);
        } else {
            int available = activeGameCache.getCurrentPlayerProperty().get().resources()
                .getOrDefault(resource, 0);
            // Player is offering resources, so they cannot offer more than they have.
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
        updateResourceCountLabel();
    }

    public Button getAddButton() {
        return addButton;
    }

    public Button getSubtractButton() {
        return subtractButton;
    }
}
