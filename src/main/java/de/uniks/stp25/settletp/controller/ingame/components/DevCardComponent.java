package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.DevelopmentCard;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import java.util.List;
import javafx.beans.property.ObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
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
    @FXML
    public Button devCardButton;

    @Param("cardType")
    public DevelopmentCardType cardType;
    @Param("selection")
    public ObjectProperty<DevCardComponent> selection;
    @Param("hovered")
    public ObjectProperty<DevCardComponent> hovered;

    @Inject
    App app;
    @Inject
    ActiveGameCache activeGameCache;

    private final ListChangeListener<DevelopmentCard> devCardListener = c -> updateDevCardCount(activeGameCache.getCurrentPlayerProperty().get());
    private final ChangeListener<Player> playerChangeListener = (obs, oldPlayer, newPlayer) -> {
        if (oldPlayer != null && oldPlayer.developmentCards() instanceof ObservableList) {
            ((ObservableList<DevelopmentCard>) oldPlayer.developmentCards()).removeListener(devCardListener);
        }
        if (newPlayer != null && newPlayer.developmentCards() instanceof ObservableList) {
            ((ObservableList<DevelopmentCard>) newPlayer.developmentCards()).addListener(devCardListener);
        }
        updateDevCardCount(newPlayer);
    };
    private boolean selected = false;

    @Inject
    public DevCardComponent() {
    }

    @OnRender
    public void render() {
        activeGameCache.getCurrentPlayerProperty().addListener(playerChangeListener);
        Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
        if (currentPlayer != null && currentPlayer.developmentCards() instanceof ObservableList) {
            ((ObservableList<DevelopmentCard>) currentPlayer.developmentCards()).addListener(devCardListener);
        }
        updateDevCardCount(currentPlayer);

        devCardButton.setOnMouseClicked(event -> {
            if (devCardButton.isDisabled()) return;
            setSelected(!selected);
            if (selected) {
                selection.set(this);
            } else {
                if (selection.get() == this) {
                    selection.set(null);
                }
            }
        });

        devCardButton.hoverProperty().addListener((obs, oldVal, newVal) -> {
            if (devCardButton.isDisabled()) return;
            if (newVal) {
                hovered.set(this);
            } else {
                if (hovered.get() == this) {
                    hovered.set(null);
                }
            }
        });

        selection.addListener((obs, oldSelection, newSelection) -> {
            if (newSelection != this && selected) {
                setSelected(false);
            }
            updateImage();
        });

        hovered.addListener((obs, oldHover, newHover) -> updateImage());
        updateImage();
    }

    private void updateDevCardCount(Player player) {
        if (player == null || player.developmentCards() == null) {
            devCardCountLabel.setText("0");
            devCardButton.setDisable(true);
            return;
        }

        List<DevelopmentCard> cardsOfType = player.developmentCards().stream()
            .filter(card -> card.type().equals(cardType.getType()))
            .toList();

        long totalCount = cardsOfType.size();
        long unlockedCount = cardsOfType.stream().filter(card -> !card.locked()).count();

        devCardCountLabel.setText(String.valueOf(totalCount));
        devCardButton.setDisable(unlockedCount <= 0);

        if (unlockedCount <= 0 && selected) {
            setSelected(false);
            if (selection.get() != null && selection.get() == this) {
                selection.set(null);
            }
        }
    }

    public void setSelected(boolean selected) {
        this.selected = selected;
        updateImage();
    }

    private void updateImage() {
        boolean showSelected = false;
        if (hovered.get() == this) {
            showSelected = true;
        } else if (selected) {
            showSelected = hovered.get() == null;
        }
        devCardImage.setImage(DevelopmentCardType.textureFor(cardType, showSelected));
    }

    @OnDestroy
    public void destroy() {
        activeGameCache.getCurrentPlayerProperty().removeListener(playerChangeListener);
        Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
        if (currentPlayer != null && currentPlayer.developmentCards() instanceof ObservableList) {
            ((ObservableList<DevelopmentCard>) currentPlayer.developmentCards()).removeListener(devCardListener);
        }
    }
}
