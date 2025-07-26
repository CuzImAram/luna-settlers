package de.uniks.stp25.settletp.controller.gameover.components;

import static de.uniks.stp25.settletp.util.ControllerUtil.configureListView;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.GameOverCache;
import java.util.Comparator;
import java.util.Map;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.ListView;
import javafx.scene.layout.HBox;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;

@Component(view = "PlayerListComponent.fxml")
public class PlayerListComponent extends HBox {

    @FXML
    public ListView<Player> playerListView;

    @Inject
    Provider<PlayerStatComponent> playerStatComponentProvider;

    @Inject
    public GameOverCache gameOverCache;

    @Inject
    App app;

    @Inject
    public PlayerListComponent() {
    }

    @OnRender
    public void renderPlayers() {
        SortedList<Player> sortedList = new SortedList<>(gameOverCache.getPlayers(),
            Comparator.comparing(Player::victoryPoints).reversed());

        playerListView.setItems(sortedList);

        configureListView(app, playerListView, gameOverCache.getPlayers(),
            player -> app.initAndRender(playerStatComponentProvider.get(),
                Map.of("player", player, "place", sortedList.indexOf(player))));
    }
}
