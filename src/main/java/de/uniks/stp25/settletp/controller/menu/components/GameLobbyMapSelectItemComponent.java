package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.MapTemplateCache;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.MapTemplateUtil;
import java.util.Objects;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.ReusableItemComponent;
import org.fulib.fx.controller.Subscriber;
import org.jetbrains.annotations.NotNull;

@Component(view = "GameLobbyMapSelectItemComponent.fxml")
public class GameLobbyMapSelectItemComponent extends StackPane {
    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(GameLobbyMapSelectItemComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public ImageView mapImage;
    @FXML
    public Label voteCountLabel;
    @FXML
    public ImageView upvoteButton;
    @FXML
    public ImageView downvoteButton;


    /* __________ Injects __________ */
    @Inject
    TokenProvider tokenProvider;
    @Inject
    public WebSocketBus webSocketBus;

    /* __________ Params __________ */
    @Param("overlayPane")
    StackPane overlayPane;
    @Param("gameCache")
    public GameCache gameCache;
    @Param("subscriber")
    public Subscriber subscriber;
    @Param("mapTemplate")
    public MapTemplate mapTemplate;
    @Param("parentComponent")
    public GameLobbyMapMenuComponent parentComponent;

    /* __________ Vars __________ */
    private boolean isSelected = false;

    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public GameLobbyMapSelectItemComponent() {
    }

    /* __________ Methods __________ */

    @OnRender
    public void onRender() {
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

}
