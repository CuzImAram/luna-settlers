package de.uniks.stp25.settletp.controller.menu;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;
import org.fulib.fx.annotation.controller.Component;

import javax.inject.Inject;

@Component(view = "MessageView.fxml")
public class MessageComponent extends HBox {
    @FXML
    private Text Message;
    @FXML
    private Label timeStamp;

    @Inject
    public MessageComponent() {
        // Default constructor
    }

    public void setMessage(String message, String time) {
        this.Message.setText(message);
        this.timeStamp.setText(time);
    }

}
