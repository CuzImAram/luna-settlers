package de.uniks.stp25.settletp.controller.gameover.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;

import javax.inject.Inject;
import javax.inject.Provider;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;

@Component(view = "PlayerListComponent.fxml")
public class PlayerListComponent extends HBox {

    @FXML
    public ListView<Player> playerListView;

    @Inject
    Provider<PlayerStatComponent> playerStatComponentProvider;

    @Inject
    public ActiveGameCache activeGameCache;

    @Inject
    App app;

    @Inject
    public PlayerListComponent() {
    }

    @OnInit
    public void init() {
    }

    @OnRender
    public void renderPlayers() {
        System.out.println(playerListView.getItems() + "listview players");
        System.out.println(activeGameCache.getPlayers() + "agc players");
        configureListView(app, playerListView, activeGameCache.getPlayers(),
                player -> app.initAndRender(playerStatComponentProvider.get()));
    }
}
