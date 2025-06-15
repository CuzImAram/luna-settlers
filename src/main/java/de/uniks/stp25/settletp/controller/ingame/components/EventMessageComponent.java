package de.uniks.stp25.settletp.controller.ingame.components;


import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.State;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.services.ActiveGameService;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;
import java.util.Map;

@Component(view = "EventMessageComponent.fxml")
public class EventMessageComponent extends VBox {
    @FXML
    public Label eventLabel;

    @Param("move")
    public Map<String, String> move;

    @Inject
    ActiveGameCache activeGameCache;

    @Inject
    ActiveGameService activeGameService;

    @Inject
    public EventMessageComponent() {
    }

    @OnRender
    public void renderEventMessage() {
        String actionType = move.get("action");
        String playerName = move.get("name");

        switch (actionType) {
            case "founding-roll" -> {
                int roll = activeGameCache.getMove().get().roll();
                eventLabel.setText(playerName + " rolled a " + roll + ".");
            }
            case "founding-settlement-1" -> eventLabel.setText(playerName + " placed their first Outpost.");
            case "founding-settlement-2" -> {
                State currentGameState = activeGameCache.getState().get();
                String currentPlayerID = currentGameState.expectedMoves().getFirst().players().getFirst();
                Player currentPlayer = activeGameService.getPlayerByID(currentPlayerID);
                // eventLabel.setText(playerName + " placed their second Outpost and received " + getResources(currentPlayer));
                eventLabel.setText(playerName + " placed their second Outpost.");
            }
            case "founding-road-1" -> eventLabel.setText(playerName + " placed their first Hyperlane.");
            case "founding-road-2" -> eventLabel.setText(playerName + " placed their second Hyperlane.");
            case "roll" -> {
                int roll = activeGameCache.getMove().get().roll();
                eventLabel.setText(playerName + " rolled a " + roll + ". ");
            }
            case "build" -> eventLabel.setText(playerName + " build.");
        }
    }

//    private String getResources(Player currentPlayer) {
//        List<String> startingResources = new ArrayList<>();
//        Map <Resources, Integer> resources = currentPlayer.resources();
//
//        Platform.runLater(() -> {
//            if (resources.get(Resources.ORE) != 0) {
//                startingResources.add(resources.get(Resources.ORE) + "Helium");
//            }
//            if (resources.get(Resources.BRICK) != 0) {
//                startingResources.add(resources.get(Resources.BRICK) + "Alloy");
//            }
//            if (resources.get(Resources.GRAIN) != 0) {
//                startingResources.add(resources.get(Resources.GRAIN) + "Food");
//            }
//            if (resources.get(Resources.WOOL) != 0) {
//                startingResources.add(resources.get(Resources.WOOL) + "Biofiber");
//            }
//            if (resources.get(Resources.LUMBER) != 0) {
//                startingResources.add(resources.get(Resources.LUMBER) + "Carbonfiber");
//            }
//
//        });
//        return startingResources.toString();
//    }
}
