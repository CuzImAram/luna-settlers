package de.uniks.stp25.settletp.controller.gameover.components;

import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.image.*;
import javafx.scene.layout.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;

@Component(view = "StatisticsCountComponent.fxml")
public class StatisticsCountComponent extends VBox {

    @FXML
    public ImageView imageView;
    @FXML
    public Label countLabel;

    @Param("image")
    Image image;
    @Param("count")
    Integer count;

    @Inject
    public StatisticsCountComponent() {

    }

    @OnRender
    public void render() {
        this.imageView.setImage(image);
        this.countLabel.setText(count.toString());
    }
}
