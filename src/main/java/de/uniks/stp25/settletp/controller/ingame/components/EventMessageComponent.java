package de.uniks.stp25.settletp.controller.ingame.components;


import de.uniks.stp25.settletp.model.Move;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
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
    public EventMessageComponent() {
    }

    @OnRender
    public void renderEventMessage() {
        String actionType = move.get("action");
        String playerName = move.get("name");
        switch (actionType) {
            case "founding-roll" -> eventLabel.setText("0");
            case "founding-settlement-1" -> eventLabel.setText("1");
            case "founding-settlement-2" -> eventLabel.setText("2");
            case "founding-road-1" -> eventLabel.setText("3");
            case "founding-road-2" -> eventLabel.setText("4");
            case "roll" -> eventLabel.setText("5");
            case "build" -> eventLabel.setText("6");
        }
    }
}
