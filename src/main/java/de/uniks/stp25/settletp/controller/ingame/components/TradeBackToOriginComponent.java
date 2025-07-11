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
import javafx.application.Platform;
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
    public Label counterOfferLabel;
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
    public Player selectedPartner;
    private final java.util.List<TradeStatusComponent> renderedStatusComponents = new java.util.ArrayList<>();

    /* __________ Helpers __________ */

    /**
     * Exposes the list of TradeStatusComponents rendered inside this component. Tests can use this
     * to inspect or simulate interactions.
     *
     * @return an unmodifiable view of the rendered TradeStatusComponents
     */
    public java.util.List<TradeStatusComponent> getRenderedStatusComponents() {
        return java.util.Collections.unmodifiableList(renderedStatusComponents);
    }

    /**
     * Checks whether the current player has sufficient resources to honor the negative part of a
     * trade offer (resources they must give away).
     */
    private boolean canAcceptOffer(Map<Resources, Integer> offer) {
        if (offer == null) {
            return false;
        }
        Map<Resources, Integer> myRes =
            activeGameCache.getCurrentPlayerProperty().get().resources();
        for (var entry : offer.entrySet()) {
            int v = entry.getValue();
            if (v < 0) { // we must give this amount
                int have = myRes.getOrDefault(entry.getKey(), 0);
                if (have < -v) {
                    return false; // not enough
                }
            }
        }
        return true;
    }

    /**
     * Enables or disables the acceptTradeButton based on the current offer.
     */
    private void updateAcceptButtonState(Map<Resources, Integer> offer) {
        acceptTradeButton.setDisable(!canAcceptOffer(offer));
    }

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
        activeGameService.addDispatcher(this);
    }

    @OnRender
    public void prepareButtons() {
        revokeTradeButton.setOnAction(this::handleRevokeTradeButton);
        acceptTradeButton.setOnAction(this::handleAcceptTradeButton);
        // locked by default – will be enabled once a satisfiable offer is selected
        acceptTradeButton.setDisable(true);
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
            }
        }
        this.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        // initialize resource count labels
        Platform.runLater(() -> {
            var offer = activeGameCache.getCurrentTradeOffer();
            updateResourceCountLabel(resourceCountFood, offer.getOrDefault(Resources.GRAIN, 0));
            updateResourceCountLabel(resourceCountBiofiber, offer.getOrDefault(Resources.WOOL, 0));
            updateResourceCountLabel(resourceCountCarbonfiber,
                offer.getOrDefault(Resources.LUMBER, 0));
            updateResourceCountLabel(resourceCountAlloys, offer.getOrDefault(Resources.BRICK, 0));
            updateResourceCountLabel(resourceCountHelium, offer.getOrDefault(Resources.ORE, 0));
        });
    }


    /**
     * Cleans up this component: removes it from the ingame stack and destroys all child
     * components.
     */
    @OnDestroy
    public void destroy() {
        // Call destroy() on all rendered TradeStatusComponents
        renderedStatusComponents.forEach(TradeStatusComponent::destroy);
        renderedStatusComponents.clear();
        activeGameService.removeDispatcher(this);
        // Remove this component from the ingame stack
        if (ingamePane != null) {
            StackPane centerPane = (StackPane) ingamePane.lookup("#centerPane");
            centerPane.getChildren().remove(this);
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
        ObservableList<Player> players = activeGameCache.getPlayers();
        if (!players.stream().allMatch(p -> activeGameCache.getUsers().containsKey(p.userId()))) {
            log.info(
                "TBTOC", "Waiting for user data: {}/{} loaded, skipping render.",
                activeGameCache.getUsers().size(), players.size()
            );
            // disable accept button until a partner is selected with a valid offer
            acceptTradeButton.setDisable(true);
            return;
        }
        Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
        configureListView(
            app,
            tradeStatusList,
            players.filtered(
                p -> !p.userId().equals(currentPlayer.userId())),
            player -> {
                var user = activeGameCache.getUsers().get(player.userId());
                if (user == null) {
                    user = new User(player.userId(), "", "online", "", "", null);
                }
                TradeStatusComponent tradeStatusComponent = tradeStatusComponentProvider.get();
                renderedStatusComponents.add(tradeStatusComponent);
                Node node = app.initAndRender(
                    tradeStatusComponent,
                    Map.of(
                        "player", player,
                        "user", user,
                        "parent", this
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
                    // init resource counts based on initial trade offer
                    var offer = Resources.invert(player.previousTradeOffer());
                    log.debug("TBTOC", "Offer: {}", offer.toString());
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
                    // Enable/disable accept button based on affordability
                    updateAcceptButtonState(offer);
                    // Show or hide counter‑offer label depending on this player's trade status
                    if (player.tradeStatus() == 3) {
                        counterOfferLabel.setVisible(true);
                    } else {
                        counterOfferLabel.setVisible(false);
                    }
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
        activeGameService.cancelTradeAsOrigin();
        this.destroy();
    }

    private void handleAcceptTradeButton(ActionEvent event) {
        log.debug("TBTOC", "Accepted trade with partner: {}", selectedPartner);
        activeGameService.acceptOfferAsOrigin(selectedPartner);
        this.destroy();
    }
}
