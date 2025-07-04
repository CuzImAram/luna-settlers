package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Map;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.beans.binding.Bindings;
import javax.inject.Inject;
import javax.inject.Provider;
import java.util.Comparator;

import static de.uniks.stp25.settletp.util.ControllerUtil.*;

import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "TradeBackToOriginComponent.fxml")
public class TradeBackToOriginComponent extends StackPane {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(TradeOfferComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public Button revokeTradeButton;
    @FXML
    public Button acceptTradeButton;
    @FXML
    public Label resourceCountFood;
    @FXML
    public Label resourceCountBiofiber;
    @FXML
    public Label resourceCountCarbonfiber;
    @FXML
    public Label resourceCountAlloys;
    @FXML
    public Label resourceCountHelium;
    @FXML
    public ListView<Player> tradeStatusList;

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
    public Provider<TradeStatusComponent> tradeStatusComponentProvider;

    /* __________ Params __________ */
    @Param("ingamePane")
    StackPane ingamePane;

    /* __________ Vars __________ */
    private ObservableList<Player> players = FXCollections.observableArrayList();
    private Player selectedPartner;

    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public TradeBackToOriginComponent() {
    }

    /* __________ Methods __________ */

    /**
     * Called automatically on component initialization. Sets up the draggable behavior.
     */
    @OnInit
    public void init() {
        players = activeGameCache.getPlayers();
        activeGameService.addDispatcher(this);
    }

    @OnRender
    public void prepareButtons() {
        revokeTradeButton.setOnAction(this::handleRevokeTradeButton);
        acceptTradeButton.setOnAction(this::handleAcceptTradeButton);
    }

    @OnRender
    public void render() {
        log.debug("TBTOC", "Rendering...");
        // Insert this component just below the nixieClock VBox in the centerPane
        StackPane centerPane = (StackPane) ingamePane.lookup("#centerPane");
        if (centerPane != null) {
            Node nixieClock = centerPane.lookup("#nixieClock");
            if (nixieClock != null) {
                log.debug("TBTOC", "Found nixie clock...");
                // compute bounds
                nixieClock.applyCss();
                double offset = nixieClock.getLayoutBounds().getHeight() + 10;
                centerPane.getChildren().add(this);
                StackPane.setAlignment(this, Pos.TOP_RIGHT);
                StackPane.setMargin(this, new Insets(offset, 10, 0, 0));
            } else {
                centerPane.getChildren().add(this);
                StackPane.setAlignment(this, Pos.CENTER);
            }
        } else {
            log.debug("TBTOC", "Found nothing, adding to ingamePane...");
            ingamePane.getChildren().add(this);
            StackPane.setAlignment(this, Pos.CENTER);
        }
        this.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
    }


    /**
     * Cleans up this component: removes it from the ingame stack and destroys all child
     * components.
     */
    @OnDestroy
    public void destroy() {
        activeGameService.removeDispatcher(this);
        // Remove this component from the ingame stack
        if (ingamePane != null) {
            ingamePane.getChildren().remove(this);
            // Clean up button handlers
            revokeTradeButton.setOnAction(null);
            acceptTradeButton.setOnAction(null);
        }
    }

    /**
     * Renders each player's trade-back status in the ListView using TradeStatusComponent.
     */
    @OnRender(1)
    public void renderStatusList() {
        if (!players.stream().allMatch(p -> activeGameCache.getUsers().containsKey(p.userId()))) {
            log.info(
                "InGameController", "Waiting for user data: {}/{} geladen, überspringe Render.",
                activeGameCache.getUsers().size(), players.size()
            );
            return;
        }
        configureListView(
            app,
            tradeStatusList,
            players.filtered(
                p -> !p.userId().equals(activeGameCache.getCurrentPlayerProperty().get().userId())),
            player -> {
                var user = activeGameCache.getUsers().get(player.userId());
                if (user == null) {
                    user = new User(player.userId(), "", "online", "", "", null);
                }
                TradeStatusComponent tradeStatusComponent = tradeStatusComponentProvider.get();
                Node node = app.initAndRender(
                    tradeStatusComponent,
                    Map.of(
                        "player", player,
                        "user", user
                    )
                );
                // Update selectedPartner when this entry is clicked
                tradeStatusComponent.playerBox.setOnMouseClicked(event -> {
                    // clear previous selection styles
                    tradeStatusList.lookupAll(".player-box-selected").forEach(n -> {
                        var styles = n.getStyleClass();
                        styles.remove("player-box-selected");
                        if (!styles.contains("player-box")) {
                            styles.add("player-box");
                        }
                    });
                    // update selected partner
                    selectedPartner = player;
                    // swap style class on this box
                    var styles = tradeStatusComponent.playerBox.getStyleClass();
                    styles.remove("player-box");
                    if (!styles.contains("player-box-selected")) {
                        styles.add("player-box-selected");
                    }
                    // Update resource count labels based on selected player's previous trade offer
                    var offer = player.previousTradeOffer();
                    updateResourceCountLabel(resourceCountFood,
                        offer.getOrDefault(Resources.GRAIN, 0));
                    updateResourceCountLabel(resourceCountBiofiber,
                        offer.getOrDefault(Resources.WOOL, 0));
                    updateResourceCountLabel(resourceCountCarbonfiber,
                        offer.getOrDefault(Resources.LUMBER, 0));
                    updateResourceCountLabel(resourceCountAlloys,
                        offer.getOrDefault(Resources.BRICK, 0));
                    updateResourceCountLabel(resourceCountHelium,
                        offer.getOrDefault(Resources.ORE, 0));
                });
                return node;
            },
            Comparator.comparing(player -> {
                var user = activeGameCache.getUsers().get(player.userId());
                String name = user != null ? user.name() : null;
                return name != null ? name : "";
            })
        );
        // Adjust ListView height to fit all items and disable scrolling
        tradeStatusList.setFixedCellSize(42);
        tradeStatusList.prefHeightProperty().bind(
            Bindings.size(tradeStatusList.getItems())
                .multiply(tradeStatusList.getFixedCellSize())
                .add(2)
        );
    }

    private void handleRevokeTradeButton(ActionEvent event) {
        activeGameService.declineTrade();
        this.destroy();
    }

    private void handleAcceptTradeButton(ActionEvent event) {
        log.debug("TBTOC", "Accepted trade with partner: {}", selectedPartner);
        activeGameService.acceptOfferAsOrigin(selectedPartner);
        this.destroy();
    }

    /**
     * Updates a resource count label's text and inline color based on the given count.
     */
    private void updateResourceCountLabel(Label label, int count) {
        // show absolute value
        label.setText(String.valueOf(Math.abs(count)));
        // choose inline color
        String color;
        if (count > 0) {
            color = "rgba(0, 255, 30, 1)"; // green
        } else if (count < 0) {
            color = "rgba(202, 16, 16, 1)"; // red
        } else {
            color = "white";
        }
        // apply inline style
        label.setStyle("-fx-text-fill: " + color + " !important;");
    }
}
