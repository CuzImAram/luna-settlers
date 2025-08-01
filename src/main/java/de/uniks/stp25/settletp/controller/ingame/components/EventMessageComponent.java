package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.cache.*;
import de.uniks.stp25.settletp.model.enums.*;
import de.uniks.stp25.settletp.services.*;
import de.uniks.stp25.settletp.services.rest.*;
import de.uniks.stp25.settletp.util.*;
import java.util.*;
import java.util.Map;
import java.util.Map.Entry;
import javafx.animation.*;
import javafx.beans.binding.*;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.layout.*;
import javafx.scene.text.*;
import javafx.util.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;

@Component(view = "EventMessageComponent.fxml")
public class EventMessageComponent extends VBox {

    public static final AppLogger log = AppLogger.of(EventMessageComponent.class);

    @FXML
    public Text eventLabel;
    @FXML
    public VBox messageBox;

    String actionType;
    String playerName;

    @Param("move")
    public Move move;

    @Inject
    ActiveGameCache activeGameCache;

    @Inject
    ActiveGameService activeGameService;
    @Inject
    UserService userService;

    @Inject
    public EventMessageComponent() {
    }

    @OnRender
    public void renderEventMessage() {
        User user = activeGameCache.getUserById(move.userId());
        actionType = move.action();
        playerName = user.name();

        switch (move.action()) {
            case "founding-roll" -> eventLabel.setText("Founding rolls are being made... and set.");
            case "founding-settlement-1" ->
                eventLabel.setText(playerName + " placed their first Outpost.");
            case "founding-settlement-2" ->
                eventLabel.setText(playerName + " placed their second Outpost.");
            case "founding-road-1" ->
                eventLabel.setText(playerName + " placed their first Hyperlane.");
            case "founding-road-2" ->
                eventLabel.setText(playerName + " placed their second Hyperlane.");
            case "build-road" -> eventLabel.setText(playerName + " built a Hyperlane.");

            case "roll" -> rollString();
            case "build" -> buildEvent();
            case "victory-point" -> victoryPointString();
            case "longest-road" -> longestRoadString();
            case "biggest-alien-invasion" -> biggestAlienInvasionString();
            case "drop" -> dropString();
            case "rob" -> robString();
            case "accept" -> acceptString();
            case "dropping" -> droppingString();
            case "monopoly" -> monopolyString();
            case "year-of-plenty" -> yearOfPlentyString();
        }

        eventLabel.wrappingWidthProperty().bind(Bindings.createDoubleBinding(() -> 350.0));
    }

    private void biggestAlienInvasionString() {
        String gainOrStole = Integer.parseInt(move._id()) == 0 ? "gained" : "stole";
        eventLabel.setText(playerName + " " + gainOrStole + " the biggest alien invasion.");
    }

    private void longestRoadString() {
        String gainOrLoss = Integer.parseInt(move._id()) == 1 ? "gained" : "lost";
        eventLabel.setText(playerName + " " + gainOrLoss + " the longest Hyperlane route.");
    }

    private void rollString() {
        double delay = TimeDiceComponent.getDiceAnimationCompleteMilli();
        PauseTransition pause = new PauseTransition(Duration.millis(delay));
        pause.setOnFinished(
            event -> eventLabel.setText(playerName + " rolled a " + move.roll() + "."));
        pause.play();
    }

    private void buildEvent() {
        if (move.building() != null) {
            placeBuildingString();
        } else if (move.resources() != null && move.developmentCard() == null) {
            if ("684072366f72202b72406465".equals((move.partner()))) {
                buildTradeString(move.resources());
            } else {
                eventLabel.setText(playerName + " wants to trade with other players.");
            }
        } else if (move.developmentCard() != null) {
            developmentCardString(move);
        } else {
            eventLabel.setText(playerName + " ended their turn.");
        }
    }

    private void victoryPointString() {
        int victorypointAmount = Integer.parseInt(move._id());
        String gainOrLoss = victorypointAmount > 0 ? "gained" : "lost";
        victorypointAmount = Math.abs(victorypointAmount);
        String pointPlural = victorypointAmount == 1 ? "point" : "points";
        eventLabel.setText(
            playerName + " " + gainOrLoss + " " + victorypointAmount + " victory "
                + pointPlural + ".");
    }

    private void dropString() {
        // For each player that dropped a resource eventLog displays how many resources they dropped
        int totalLost = 0;

        Map<Resources, Integer> resources = move.resources();
        for (Entry<Resources, Integer> entry : resources.entrySet()) {
            totalLost += Math.abs(entry.getValue());
        }
        eventLabel.setText(playerName + " dropped " + totalLost + " resources.");
    }

    private void acceptString() {
        if (move.partner() != null) {
            buildTradeString(activeGameCache.getTradePartnerOffer());
        } else {
            eventLabel.setText(playerName + " denied the trade.");
        }
        log.debug("EMC", move.toString());
    }

    private void droppingString() {
        // In case players need to discard their cards this notifier is also shown
        double delay = TimeDiceComponent.getDiceAnimationCompleteMilli();
        PauseTransition pause = new PauseTransition(Duration.millis(delay));
        pause.setOnFinished(event -> eventLabel.setText(
            "A 7 was rolled. Players with more than 7 cards must discard half of them."));

        pause.play();
    }

    private void monopolyString() {
        if (move.resources() == null || move.resources().isEmpty()) {
            return;
        }
        Resources resource = move.resources().entrySet().stream()
            .filter(entry -> entry.getValue() > 0)
            .map(Entry::getKey)
            .findFirst()
            .orElse(Resources.UNKNOWN);

        eventLabel.setText("and took all " + getResourceName(resource) + ".");
    }

    private String getResourceName(Resources resource) {
        return switch (resource) {
            case ORE -> "Helium";
            case WOOL -> "Biofiber";
            case BRICK -> "Alloy";
            case GRAIN -> "Food";
            case LUMBER -> "Carbonfiber";
            default -> resource.name();
        };
    }

    private void yearOfPlentyString() {
        if (move.resources() == null || move.resources().isEmpty()) {
            return;
        }
        if (move.resources().size() == 1) {
            for (Resources r : move.resources().keySet()) {
                if (r != Resources.UNKNOWN) {
                    eventLabel.setText("and took two " + getResourceName(r) + ".");
                    return;
                }
            }
        } else if (move.resources().size() == 2) {
            StringBuilder message = new StringBuilder("and took one ");
            boolean secondResource = false;
            for (Resources r : move.resources().keySet()) {
                if (!secondResource) {
                    message.append(getResourceName(r)).append(" and one ");
                    secondResource = true;
                } else {
                    message.append(getResourceName(r)).append(".");
                }
            }

            eventLabel.setText(message.toString());
        } else {
            eventLabel.setText("and took resources.");
        }
    }

    private void placeBuildingString() {
        for (Building building : activeGameCache.getBuildings()) {
            if (building._id().equals(move.building())) {
                switch (building.type()) {
                    case BuildingEnum.SETTLEMENT ->
                        eventLabel.setText(playerName + " build an Outpost.");
                    case BuildingEnum.ROAD ->
                        eventLabel.setText(playerName + " build a Hyperlane.");
                    case BuildingEnum.CITY -> eventLabel.setText(playerName + " build a Starbase.");
                }
            }
        }
    }

    private void robString() {
        Point3D lastRob = activeGameCache.getLastRob();
        ObservableList<Tile> tiles = activeGameCache.getTiles();
        String resource = "";

        for (Tile tile : tiles) {
            if (lastRob.x() == tile.x() && lastRob.y() == tile.y()
                && lastRob.z() == tile.z()) {
                resource = getTileName(tile.type());
            }
        }
        log.debug("EMC", move.toString());

        String finalResource = resource;

        if (move.rob().target() == null) {
            eventLabel.setText(playerName + " placed the robber on " + finalResource + ".");
        } else {
            eventLabel.setText(
                playerName + " placed the robber on " + finalResource +
                    " " + playerName + " robbed " + activeGameCache.getUserById(move.rob().target())
                    .name() + ".");
        }
    }

    private String getTileName(TileType tile){
        return switch (tile) {
            case HILLS -> "the Asteroid Field";
            case DESERT -> "the Black Hole";
            case FIELDS -> "the Gaia Planet";
            case FOREST -> "the Carbon Nebula";
            case PASTURE -> "the Space Whales";
            case MOUNTAINS -> "the Moon";
            default -> "a new tile";
        };
    }

    private void developmentCardString(Move move) {
        switch (move.developmentCard()) {
            case "new" -> eventLabel.setText(playerName + " purchased a development card.");
            case "knight" -> eventLabel.setText(playerName + " played an alien card.");
            case "road-building" ->
                eventLabel.setText(playerName + " played a Hyperlane Building card.");
            case "monopoly" -> eventLabel.setText(playerName + " played a Monopoly card");
            case "year-of-plenty" ->
                eventLabel.setText(playerName + " played a Year of the Plenty card");
        }
    }

    private void buildTradeString(Map<Resources, Integer> resources) {
        List<String> given = new ArrayList<>();
        List<String> received = new ArrayList<>();

        String tradePartnerID = move.partner();
        String tradePartnerName = "the bank";

        for (Entry<Resources, Integer> entry : resources.entrySet()) {
            String resource = "";
            switch (entry.getKey()) {
                case ORE -> resource = "Helium";
                case WOOL -> resource = "Biofiber";
                case BRICK -> resource = "Alloy";
                case GRAIN -> resource = "Food";
                case LUMBER -> resource = "Carbonfiber";
            }
            if (entry.getValue() > 0) {
                received.add(entry.getValue() + " " + resource + " ");
            } else if (entry.getValue() < 0) {
                given.add(Math.abs(entry.getValue()) + " " + resource);
            }
        }

        for (Player player : activeGameCache.getPlayers()) {
            if (player.userId().equals(tradePartnerID)) {
                tradePartnerName = activeGameCache.getUsers().get(tradePartnerID).name();
                break;
            }
        }

        eventLabel.setText(playerName + " traded " + String.join(",", given)
            + " for " + String.join(",", received) + "with " + tradePartnerName + ".");
    }
}

