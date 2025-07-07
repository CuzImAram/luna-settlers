package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarCache;
import java.io.IOException;
import java.util.List;
import java.util.Random;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Cursor;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component
public class RobberPopupComponent extends VBox {

    public static final AppLogger log = AppLogger.of(RobberPopupComponent.class);

    /* FXML-fields */
    @FXML
    private HBox playerBox;
    @FXML
    private Button randomButton;

    /* Injects */
    @Inject
    TokenProvider tokenProvider;
    @Inject
    ActiveGameCache activeGameCache;
    @Inject
    ActiveGameService activeGameService;
    @Inject
    App app;

    /* Param: list op potential targets */
    @Param("players")
    public List<Player> players;

    @Inject
    public RobberPopupComponent() {

        /* ---------- manual FXMLLoader ---------- */
        FXMLLoader loader = new FXMLLoader(
            getClass().getResource("RobberPopupComponent.fxml"));

        loader.setRoot(this);
        loader.setController(this);

        try {
            loader.load();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load RobberPopupComponent.fxml", e);
        }
    }

    @OnInit
    public void init() {
    }

    @OnRender
    public void render() {
        playerBox.getChildren().clear();

        players.forEach(this::addPlayerEntry);

        randomButton.setOnAction(e -> {
            Player random = players.get(new Random().nextInt(players.size()));
            robAndClose(random);
        });
    }

    /* ───────── Helper Methods ───────── */

    private void addPlayerEntry(Player player) {
        User u = activeGameCache.getUsers().get(player.userId());

        String avatarId = u != null ? u.avatar() : null;
        String displayName = u != null ? u.name() : player.userId();

        Image img = AvatarCache.get(avatarId, 64, 64);
        ImageView avatar = new ImageView(img);
        avatar.setFitWidth(64);
        avatar.setFitHeight(64);
        avatar.setPreserveRatio(true);

        Label name = new Label(displayName);
        name.getStyleClass().add("robber-name");

        StackPane stack = new StackPane(avatar, name);
        StackPane.setAlignment(name, Pos.BOTTOM_CENTER);
        StackPane.setMargin(name, new Insets(0, 0, 4, 0));
        stack.getStyleClass().add("robber-entry");
        stack.setCursor(Cursor.HAND);

        stack.setOnMouseClicked(e -> robAndClose(player));

        playerBox.getChildren().add(stack);
    }

    private void robAndClose(Player target) {
        log.info("RPC", "Robbing {}", target.userId());
        activeGameService.robPlayer(
            target.userId(),
            activeGameCache.getLastRob().x(),
            activeGameCache.getLastRob().y(),
            activeGameCache.getLastRob().z());

        getScene().getWindow().hide();
    }

    @OnDestroy
    public void destroy() {
        log.info("RPC", "RobberPopupComponent destroyed.");
    }
}