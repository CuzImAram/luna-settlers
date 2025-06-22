package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Map;

import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javax.inject.Inject;

import javafx.util.Duration;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "EventMessageComponent.fxml")
public class EventMessageComponent extends VBox {

    public static final AppLogger log = AppLogger.of(EventMessageComponent.class);

    @FXML
    public Label eventLabel;

    StringBuilder received = new StringBuilder();
    String actionType;
    String playerName;

    @Param("move")
    public Move move;

    @Param("user")
    public User user;

    @Inject
    ActiveGameCache activeGameCache;

    @Inject
    ActiveGameService activeGameService;

    @Inject
    public EventMessageComponent() {
    }

    @OnRender
    public void renderEventMessage() {
        actionType = move.action();
        playerName = user.name();

        switch (move.action()) {
            case "roll" -> {
                double delay = TimeDiceComponent.getDiceAnimationCompleteMilli();
                PauseTransition pause = new PauseTransition(Duration.millis(delay));
                pause.setOnFinished(event -> {
                    eventLabel.setText(playerName + " rolled a " + move.roll() + ".");
                });
                pause.play();
            }
            case "founding-roll" -> eventLabel.setText("Founding: " + playerName + " rolled a " + move.roll() + ".");
            case "founding-settlement-1" -> eventLabel.setText(playerName + " placed their first Outpost.");
            case "founding-settlement-2" -> eventLabel.setText(playerName + " placed their second Outpost.");
            case "founding-road-1" ->
                eventLabel.setText(playerName + " placed their first Hyperlane.");
            case "founding-road-2" ->
                eventLabel.setText(playerName + " placed their second \n Hyperlane.");
            case "build" -> {

                if (move.building() != null) {
                    switch (move.building()) {
                        case "settlement" -> eventLabel.setText(playerName + " build an Outpost.");
                        case "road" -> eventLabel.setText(playerName + " build a Hyperlane.");
                        case "city" -> eventLabel.setText(playerName + " build a Starbase.");
                    }
                } else {
                    eventLabel.setText(playerName + " ended their turn.");
                }
            }
        }
    }
}
