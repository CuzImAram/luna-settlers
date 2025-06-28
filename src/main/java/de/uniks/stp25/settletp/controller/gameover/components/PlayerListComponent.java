package de.uniks.stp25.settletp.controller.gameover.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;

import javax.inject.Inject;
import javax.inject.Provider;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;

@Component(view = "PlayerListComponent.fxml")
public class PlayerListComponent extends HBox {

    @FXML
    private ListView<Player> playerListView;

    @Inject
    Provider<PlayerStatComponent> playerStatComponentProvider;

    @Inject
    public ActiveGameCache activeGameCache;

    @Inject
    App app;

    @Inject
    public PlayerListComponent() {
    }

    @OnRender
    public void renderPlayers() {
        configureListView(app, playerListView, activeGameCache.getPlayers(),
                player -> app.initAndRender(playerStatComponentProvider.get()));
    }
}
