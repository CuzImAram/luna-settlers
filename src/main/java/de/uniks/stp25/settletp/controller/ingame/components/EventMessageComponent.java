package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.services.ActiveGameService;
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

        System.out.println("This action: " + move.action());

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
            case "founding-settlement-2" -> {
                Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
                getResourcesSettlement(currentPlayer);
            }
            case "founding-road-1" -> eventLabel.setText(playerName + " placed their first Hyperlane.");
            case "founding-road-2" -> eventLabel.setText(playerName + " placed their second \n Hyperlane.");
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

    // Updates the received ressources
    private void getResourcesSettlement(Player player) {
        Platform.runLater(() -> {
                    if (player != null && player.resources() != null && player.remainingBuildings() != null) {
                        Map<Resources, Integer> newResources = player.resources();

                        String helium = String.valueOf(newResources.getOrDefault(Resources.ORE, 0));
                        String bioFiber = String.valueOf(newResources.getOrDefault(Resources.WOOL, 0));
                        String carbonFiber = String.valueOf(newResources.getOrDefault(Resources.LUMBER, 0));
                        String alloy = String.valueOf(newResources.getOrDefault(Resources.BRICK, 0));
                        String food = String.valueOf(newResources.getOrDefault(Resources.GRAIN, 0));

                        System.out.println("helium: " + helium);
                        System.out.println("bioFiber: " + bioFiber);
                        System.out.println("carbonFiber: " + carbonFiber);
                        System.out.println("alloy: " + alloy);
                        System.out.println("food: " + food);

                        if (!helium.equals("0")) {
                            received.append(helium).append(" Helium ");
                        }
                        if (!bioFiber.equals("0")) {
                            received.append(bioFiber).append(" Biofiber ");
                        }
                        if (!carbonFiber.equals("0")) {
                            received.append(carbonFiber).append(" Carbonfiber ");
                        }
                        if (!alloy.equals("0")) {
                            received.append(alloy).append(" Alloy ");
                        }
                        if (!food.equals("0")) {
                            received.append(food).append(" Food ");
                        }
                        eventLabel.setText(playerName + " placed their second Outpost \n and received \n" +
                                received.toString());
                    }
                }
        );
    }
}
