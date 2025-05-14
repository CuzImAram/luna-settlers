package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.Member;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.TilePane;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

@Component(view = "GameLobbyPlayerList.fxml")
public class GameLobbyPlayerListComponent extends ScrollPane {

    @FXML
    public TilePane itemListPane;

    @Inject
    public Provider<GameLobbyPlayerListItemComponent> playerListItemComponentProvider;

    @Inject
    FulibFxApp app;

    @Inject
    FxFor fxFor;

    @Inject
    Subscriber subscriber;

    @Param("game")
    Game game;
    @Param("playerList")
    ObservableList<Member> playerList;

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

        /*
        for (Member member : playerList) {
            GameLobbyPlayerListItemComponent playerListItem = app
                .initAndRender(
                    playerListItemComponentProvider.get(),
                    Map.of("member", member)
                );
            playerListItem.member = member;
            playerListItem.renderPlayerInfos();
            itemListPane.getChildren().add(playerListItem);
        }
         */
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

}
