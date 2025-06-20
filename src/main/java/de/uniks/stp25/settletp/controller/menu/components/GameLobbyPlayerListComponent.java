package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.rest.GameMembersService;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Map;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.TilePane;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

/**
 * GameLobbyPlayerListComponent is responsible for rendering the player list in the game lobby. It
 * dynamically creates player list items based on the provided player list and game context.
 */
@Component(view = "GameLobbyPlayerListComponent.fxml")
public class GameLobbyPlayerListComponent extends ScrollPane {

    public static final AppLogger log = AppLogger.of(GameLobbyPlayerListComponent.class);

    @Inject
    public Provider<GameLobbyPlayerListItemComponent> playerListItemComponentProvider;
    @Inject
    public FxFor fxFor;

    @FXML
    public TilePane itemListPane;

    @Param("subscriber")
    public Subscriber subscriber;
    @Param("gameMembersService")
    public GameMembersService gameMembersService;
    @Param("tokenProvider")
    public TokenProvider tokenProvider;
    @Param("overlayPane")
    public javafx.scene.layout.StackPane overlayPane;
    @Param("gameCache")
    public GameCache gameCache;
    @Param("playerList")
    public ObservableList<Member> playerList;

    @Inject
    public GameLobbyPlayerListComponent() {
        // Constructor for Dagger injection
    }

    @OnRender
    public void renderPlayerList() {
        log.info("GameLobby", "GameLobbyPlayerListComponent.renderPlayerList: game = {}",
            gameCache.get());
        // Ensure TilePane fills the ScrollPane viewport
        itemListPane.prefWidthProperty().unbind();
        itemListPane.prefWidthProperty().bind(this.widthProperty());
        itemListPane.prefHeightProperty().unbind();
        itemListPane.prefHeightProperty().bind(this.heightProperty());
        itemListPane.getChildren().clear();
        // Dynamically render each player item via FxFor (with fallback on errors)
        itemListPane.getChildren().clear();
        try {
            // Pass the game to each item for host logic, plus services
            Disposable disposable = fxFor.of(
                    itemListPane,
                    playerList,
                    playerListItemComponentProvider,
                    Map.of(
                        "gameCache", gameCache,
                        "playerList", playerList,
                        "gameMembersService", gameMembersService,
                        "subscriber", subscriber,
                        "tokenProvider", tokenProvider,
                        "overlayPane", overlayPane
                    ),
                    (node, member) -> log.info("WS", "Adding player item for member: {}", member)
                )
                .disposable();
            subscriber.subscribe(disposable);
        } catch (Exception e) {
            log.error("GameLobby", "FxFor failed, falling back to manual player list render", e);
            // Fallback: simple manual add of all current players
            for (Member m : playerList) {
                GameLobbyPlayerListItemComponent comp = playerListItemComponentProvider.get();
                comp.member = m;
                comp.gameCache = gameCache;
                comp.playerList = playerList;
                comp.gameMembersService = gameMembersService;
                comp.subscriber = subscriber;
                comp.tokenProvider = tokenProvider;
                comp.overlayPane = overlayPane;
                comp.renderPlayerInfos();
                itemListPane.getChildren().add(comp);
            }
        }
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

}
