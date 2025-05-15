package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
// Removed shared UserService; items fetch user data themselves
import de.uniks.stp25.settletp.util.AppLogger;
// FXCollections2 removed; individual items handle their own data fetching
import java.util.Map;
import javafx.collections.ObservableList;
// ObservableMap removed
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

@Component(view = "GameLobbyPlayerList.fxml")
public class GameLobbyPlayerListComponent extends ScrollPane {

    public static final AppLogger log = AppLogger.of(GameLobbyPlayerListComponent.class);

    @FXML
    public TilePane itemListPane;

    @Inject
    public Provider<GameLobbyPlayerListItemComponent> playerListItemComponentProvider;


    @Inject
    public FxFor fxFor;

    @Inject
    public Subscriber subscriber;

    @Param("game")
    public Game game;
    @Param("playerList")
    public ObservableList<Member> playerList;

    @Inject
    public GameLobbyPlayerListComponent() {
        // Constructor for Dagger injection
    }

    // Removed shared userService injection

    @OnRender
    public void renderPlayerList() {
        log.info("GameLobby", "GameLobbyPlayerListComponent.renderPlayerList: game = {}", game);
        // Ensure TilePane fills the ScrollPane viewport
        itemListPane.prefWidthProperty().unbind();
        itemListPane.prefWidthProperty().bind(this.widthProperty());
        itemListPane.prefHeightProperty().unbind();
        itemListPane.prefHeightProperty().bind(this.heightProperty());
        itemListPane.getChildren().clear();
        // Dynamically render each player item
        subscriber.subscribe(
            fxFor.of(
                itemListPane,
                playerList,
                playerListItemComponentProvider,
                Map.of(),
                (node, member) -> {}
            ).disposable()
        );
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

}
