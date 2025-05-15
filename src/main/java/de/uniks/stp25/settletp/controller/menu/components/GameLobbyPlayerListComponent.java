package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.TilePane;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;
import org.fulib.fx.annotation.event.OnDestroy;

@Component(view = "GameLobbyPlayerList.fxml")
public class GameLobbyPlayerListComponent extends ScrollPane {

    @FXML
    public TilePane itemListPane;

    @Inject
    public Provider<GameLobbyPlayerListItemComponent> playerListItemComponentProvider;

    @Inject
    public FulibFxApp app;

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

    @OnRender
    public void renderPlayerList() {
        itemListPane.getChildren().clear();
        subscriber.subscribe(
            fxFor.of(itemListPane, playerList, playerListItemComponentProvider).disposable()
        );
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

}
