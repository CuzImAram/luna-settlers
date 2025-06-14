package de.uniks.stp25.settletp.controller.ingame.components;


import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import org.fulib.fx.annotation.controller.Component;

import javax.inject.Inject;

@Component(view = "EventMessageComponent.fxml")
public class EventMessageComponent extends VBox{
    @FXML
    public Label eventLabel;

    @Inject
    public EventMessageComponent() {
    }
}
