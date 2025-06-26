package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.collections.ObservableMap;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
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

    /* __________ Vars __________ */
    // Tracks how many resources are offered (+) or requested (-)
    private int resourceCount = 0;

    /* __________ Constructor __________ */
    @Inject
    public TradeOfferResourceComponent() {
    }

    /* __________ Methods __________ */
    @OnInit
    public void init() {
    }

    @OnRender(1)
    public void render() {
        resourceImage.setImage(Resources.textureFor(resource));
        initResourceCounter();
        initRatioLabel();
    }

    /**
     * Inits the resourceCounter text and style and attaches button handlers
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

    private void initRatioLabel() {
        ObservableMap<Resources, Integer> tradeRatios = activeGameCache.getTradeRatios();
        int ratio = tradeRatios.getOrDefault(resource, 4);
        ratioLabel.setText(ratio + ":1");
    }

    /**
     * Updates the resourceCountLabel text and style based on current resourceCount. Displays the
     * absolute count and applies the corresponding color class.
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
    }
}
