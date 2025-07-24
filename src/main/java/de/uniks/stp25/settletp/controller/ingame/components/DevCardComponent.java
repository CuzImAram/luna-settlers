package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.DevelopmentCard;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import java.util.List;
import javafx.beans.property.ObjectProperty;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.util.Duration;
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

    private final ChangeListener<Player> playerChangeListener = (obs, oldPlayer, newPlayer) -> updateDevCardCount(newPlayer);
    private boolean selected = false;
    private Tooltip devCardTooltip;

    @Inject
    public DevCardComponent() {
    }

    @OnRender
    public void render() {
        devCardTooltip = new Tooltip();
        devCardTooltip.getStyleClass().add("trade-pane");
        devCardTooltip.setShowDelay(Duration.seconds(0.5));
        devCardButton.setTooltip(devCardTooltip);
        setButtonDisabled(true);

        activeGameCache.getCurrentPlayerProperty().addListener(playerChangeListener);
        updateDevCardCount(activeGameCache.getCurrentPlayerProperty().get());

        devCardButton.setOnMouseClicked(event -> {
            if (cardType == DevelopmentCardType.VICTORY_POINT) {
                return;
            }
            if (devCardButton.getOpacity() != 1.0) {
                return; // Manually check for "disabled" state
            }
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
            if (devCardButton.getOpacity() != 1.0) return; // Manually check for "disabled" state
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
        String tooltipText = cardType.getDescriptionToolTip();
        if (player == null || player.developmentCards() == null) {
            devCardCountLabel.setText("0");
            setButtonDisabled(true);
            devCardTooltip.setText(tooltipText);
            return;
        }

        // Filter out revealed cards as they are no longer available to use
        List<DevelopmentCard> cardsOfType = player.developmentCards().stream()
            .filter(card -> card.type().equals(cardType.getType()))
            .filter(card -> !card.revealed()) // Only count unrevealed cards
            .toList();

        long totalCount = cardsOfType.size();
        long unlockedCount = cardsOfType.stream().filter(card -> !card.locked()).count();

        devCardCountLabel.setText(String.valueOf(totalCount));
        if (cardType == DevelopmentCardType.VICTORY_POINT) {
            setButtonDisabled(true);
        } else {
            setButtonDisabled(unlockedCount <= 0);
        }

        if (unlockedCount <= 0 && totalCount > 0 && cardType != DevelopmentCardType.VICTORY_POINT) {
            tooltipText += " Can't be played out yet.";
        }
        devCardTooltip.setText(tooltipText);

        if (unlockedCount <= 0 && selected) {
            setSelected(false);
            if (selection.get() != null && selection.get() == this) {
                selection.set(null);
            }
        }
    }

    private void setButtonDisabled(boolean disabled) {
        devCardButton.setOpacity(disabled ? 0.5 : 1.0);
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
    }
}
