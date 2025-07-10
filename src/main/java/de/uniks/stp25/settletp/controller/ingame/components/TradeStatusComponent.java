package de.uniks.stp25.settletp.controller.ingame.components;

import dagger.internal.Provider;
import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarUtil;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.MapChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.application.Platform;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "TradeStatusComponent.fxml")
public class TradeStatusComponent extends StackPane {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(TradeOfferComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public ImageView playerImage;
    @FXML
    public Label playerNameLabel;
    @FXML
    public ImageView counterOffer;
    @FXML
    public HBox playerBox;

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
    Provider<TradeBackToOriginComponent> tradeBackToOriginComponentProvider;

    /* __________ Params __________ */
    @Param("player")
    Player player;
    @Param("user")
    User user;

    /* __________ Vars __________ */
    private final List<MapChangeListener<String, User>> listeners = new ArrayList<>();

    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public TradeStatusComponent() {
    }

    /* __________ Methods __________ */

    /**
     * Called automatically on component initialization. Sets up the FXML field listeners.
     */
    @OnInit
    public void init() {
        listeners.add(change -> {
            if (user == null || user._id() == null) {
                return;
            }
            if (change.getKey().equals(user._id())) {
                if (change.wasAdded()) {
                    user = change.getValueAdded();
                }
                renderUserInfo();
            }
        });

        listeners.forEach(it -> this.activeGameCache.getUsers().addListener(it));

        // Initialize status style on startup on the JavaFX thread
        Platform.runLater(this::updateStatusStyle);
    }

    /**
     * Renders the player avatar and name label.
     */
    @OnRender
    public void renderUserInfo() {
        if (user == null) {
            return; // nothing to render yet
        }
        log.debug("TSC", "Rendering...");
        playerNameLabel.setText(user.name() != null ? user.name() : "");
        playerImage.setImage(AvatarUtil.loadAvatar(user.avatar(), 32, 32));
    }

    /**
     * Cleans up this component: removes it from the ingame stack and destroys all child
     * components.
     */
    @OnDestroy
    public void destroy() {
        // Reset visual state to "case 0" defaults
        playerBox.setDisable(true);
        playerNameLabel.setStyle("-fx-text-fill: white;");
        counterOffer.setVisible(false);

        // Remove previously registered listeners
        listeners.forEach(it -> this.activeGameCache.getUsers().removeListener(it));
    }

    /**
     * Updates the playerBox enablement, name label color, and counterOffer visibility based on the
     * current trade status for this player.
     */
    private void updateStatusStyle() {
        TradeBackToOriginComponent parent = tradeBackToOriginComponentProvider.get();
        int status = player.tradeStatus();
        log.debug("TSC", "Update label case {}", status);
        switch (status) {
            case 0:
                playerBox.setDisable(true);
                playerNameLabel.setStyle("-fx-text-fill: white;");
                counterOffer.setVisible(false);
                parent.counterOfferLabel.setVisible(false);
                break;
            case 1:
                playerBox.setDisable(true);
                playerNameLabel.setStyle("-fx-text-fill: red;");
                counterOffer.setVisible(false);
                parent.counterOfferLabel.setVisible(false);
                break;
            case 2:
                playerBox.setDisable(false);
                playerNameLabel.setStyle("-fx-text-fill: green;");
                counterOffer.setVisible(false);
                parent.counterOfferLabel.setVisible(false);
                break;
            case 3:
                playerBox.setDisable(false);
                playerNameLabel.setStyle("-fx-text-fill: white;");
                counterOffer.setVisible(true);
                parent.counterOfferLabel.setVisible(true);
                break;
        }
    }
}
