package de.uniks.stp25.settletp.controller.gameover.components;

import static de.uniks.stp25.settletp.util.ControllerUtil.*;

import de.uniks.stp25.settletp.*;
import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.*;
import java.util.*;
import java.util.Map;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;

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
        configureListView(app, playerListView, gameOverCache.getPlayers(),
            player -> app.initAndRender(playerStatComponentProvider.get(),
                Map.of("player", player, "place", gameOverCache.getPlayers()
                    .sorted(Comparator.comparing(Player::victoryPoints).reversed())
                    .indexOf(player))),
            Comparator.comparing(Player::victoryPoints).reversed());
    }
}
