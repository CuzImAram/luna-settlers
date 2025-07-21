package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;

@Component(view = "EditMenuComponent.fxml")
public class EditMenuComponent extends HBox {

    /* __________ FXML Elements __________ */
    @FXML public Label mapIdLabel;
    @FXML public Label nameLabel;
    @FXML public Label createdLabel;
    @FXML public ImageView iconImageView;
    @FXML public Button editButton;
    @FXML public Button deleteButton;

    /* __________ Injects __________ */

    /* __________ Params __________ */
    @Param("item")
    public MapTemplate mapTemplate;
    @Param("currentUserId")
    public String currentUserId;


    @Inject
    public EditMenuComponent () {
        // Default constructor
    }

    @OnRender
    public void render() {
        nameLabel.setText(mapTemplate.name().toLowerCase());
        mapIdLabel.setText(mapTemplate._id());
        if(!mapTemplate.createdBy().equals(currentUserId)) {
            deleteButton.setDisable(true);
            deleteButton.setVisible(false);
        }

    }
}
