package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Map;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.controller.ingame.components.TradeOfferResourceComponent;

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

    /* __________ Params __________ */
    @Param("ingamePane")
    StackPane ingamePane;
    @Param("tradeButton")
    Button tradeButton;

    /* __________ Vars __________ */
    TradeOfferResourceComponent foodComponent = new TradeOfferResourceComponent();
    TradeOfferResourceComponent biofiberComponent = new TradeOfferResourceComponent();
    TradeOfferResourceComponent carbonfiberComponent = new TradeOfferResourceComponent();
    TradeOfferResourceComponent alloysComponent = new TradeOfferResourceComponent();
    TradeOfferResourceComponent heliumComponent = new TradeOfferResourceComponent();

    /* __________ Constructor __________ */
    @Inject
    public TradeOfferComponent() {
    }

    /* __________ Methods __________ */
    @OnInit
    public void init() {
        tradeButton.setOnAction(this::handleTradeButton);
    }

    private void handleTradeButton(ActionEvent event) {
        // Ensure this trade offer pane is shown in the center of the ingame stack
        ingamePane.getChildren().remove(this);
        ingamePane.getChildren().add(this);
        this.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        StackPane.setAlignment(this, Pos.CENTER);
    }

    @OnRender
    public void renderResourceControls() {
        resourceContainer.getChildren().clear();

        foodComponent = app.initAndRender(
            foodComponent,
            Map.of("resource", Resources.GRAIN)
        );
        biofiberComponent = app.initAndRender(
            biofiberComponent,
            Map.of("resource", Resources.WOOL)
        );
        carbonfiberComponent = app.initAndRender(
            carbonfiberComponent,
            Map.of("resource", Resources.LUMBER)
        );
        alloysComponent = app.initAndRender(
            alloysComponent,
            Map.of("resource", Resources.BRICK)
        );
        heliumComponent = app.initAndRender(
            heliumComponent,
            Map.of("resource", Resources.ORE)
        );

        resourceContainer.getChildren().add(foodComponent);
        resourceContainer.getChildren().add(biofiberComponent);
        resourceContainer.getChildren().add(carbonfiberComponent);
        resourceContainer.getChildren().add(alloysComponent);
        resourceContainer.getChildren().add(heliumComponent);
    }
}
