package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.ArrayList;
import java.util.List;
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
import org.fulib.fx.annotation.event.OnDestroy;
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
    @Inject
    public Provider<TradeOfferResourceComponent> tradeOfferResourceComponentProvider;

    /* __________ Params __________ */
    @Param("ingamePane")
    StackPane ingamePane;
    @Param("tradeButton")
    Button tradeButton;

    /* __________ Vars __________ */

    private List<TradeOfferResourceComponent> tradeOfferResourceComponents = new ArrayList<>();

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
        for (Resources resource : Resources.values()) {
            if (resource.equals(Resources.UNKNOWN)) {
                continue;
            }
            initComponent(resource);
        }
    }

    private void initComponent(Resources resource) {
        TradeOfferResourceComponent component = tradeOfferResourceComponentProvider.get();
        component = app.initAndRender(component, Map.of("resource", resource));
        resourceContainer.getChildren().add(component);
        tradeOfferResourceComponents.add(component);
    }

    @OnDestroy
    public void destroy() {
        // Remove this component from the ingame stack
        ingamePane.getChildren().remove(this);
        // Destroy each child resource component
        for (TradeOfferResourceComponent comp : tradeOfferResourceComponents) {
            comp.destroy();
        }
        // Clear UI and internal lists
        resourceContainer.getChildren().clear();
        tradeOfferResourceComponents.clear();
    }

}
