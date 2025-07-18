package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.enums.DevelopmentCardType;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;

@Component(view = "DevCardComponent.fxml")
public class DevCardComponent extends StackPane {

    @FXML
    public ImageView devCardImage;
    @FXML
    public Label devCardCountLabel;

    @Param("cardType")
    public DevelopmentCardType cardType;

    @Inject
    App app;

    @Inject
    public DevCardComponent() {
    }

    @OnRender
    public void render() {
        devCardImage.setImage(DevelopmentCardType.textureFor(cardType, false));
        devCardCountLabel.setText("0"); // Placeholder
    }
}

