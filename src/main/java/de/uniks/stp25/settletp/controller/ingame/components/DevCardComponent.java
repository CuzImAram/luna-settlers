package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.DevelopmentCard;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;

@Component(view = "DevCardComponent.fxml")
public class DevCardComponent extends StackPane {

    @FXML
    public ImageView devCardImage;
    @FXML
    public Label devCardCountLabel;

    @Param("cardType")
    public DevelopmentCardType cardType;

    private final ChangeListener<Player> playerChangeListener = (obs, oldPlayer, newPlayer) -> updateDevCardCount(newPlayer);

    @Inject
    App app;
    @Inject
    ActiveGameCache activeGameCache;


    @Inject
    public DevCardComponent() {
    }

    @OnRender
    public void render() {
        devCardImage.setImage(DevelopmentCardType.textureFor(cardType, false));
        activeGameCache.getCurrentPlayerProperty().addListener(playerChangeListener);
        updateDevCardCount(activeGameCache.getCurrentPlayerProperty().get());
    }

    private void updateDevCardCount(Player player) {
        if (player == null || player.developmentCards() == null) {
            devCardCountLabel.setText("0");
            return;
        }

        long count = player.developmentCards().stream()
            .filter(card -> card.type().equals(cardType.getType()))
            .count();

        devCardCountLabel.setText(String.valueOf(count));
    }

    @OnDestroy
    public void destroy() {
        activeGameCache.getCurrentPlayerProperty().removeListener(playerChangeListener);
    }
}
