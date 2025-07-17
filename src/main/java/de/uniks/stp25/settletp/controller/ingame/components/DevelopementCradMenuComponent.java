package de.uniks.stp25.settletp.controller.ingame.components;

import javafx.event.EventHandler;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

import javax.inject.Inject;

@Component(view = "DevelopementCradMenuComponent.fxml")
public class DevelopementCradMenuComponent extends StackPane {

    @FXML
    private StackPane menuStackPane;
    @FXML
    private Button openMenuButton;
    @FXML
    public HBox devCardContainer;
    @FXML
    public Button acceptButton;

    @Param("parentOverlay")
    public StackPane parentOverlay;

    private final EventHandler<MouseEvent> closeMenuHandler = event -> {
        // If the menu is visible and the click was outside of this component
        if (menuStackPane.isVisible() && !this.getBoundsInParent().contains(event.getX(), event.getY())) {
            menuStackPane.setVisible(false);
            openMenuButton.setVisible(true);
        }
    };

    @Inject
    public DevelopementCradMenuComponent() {
    }

    @OnRender
    public void render() {
        openMenuButton.setOnAction(event -> {
            openMenuButton.setVisible(false);
            menuStackPane.setVisible(true);
        });

        parentOverlay.addEventFilter(MouseEvent.MOUSE_CLICKED, closeMenuHandler);

        parentOverlay.getChildren().add(this);
        StackPane.setAlignment(this, Pos.BOTTOM_LEFT);
        StackPane.setMargin(this, new Insets(0, 0, 10, 10));
    }

    public void destroy() {
        parentOverlay.getChildren().remove(this);
        parentOverlay.removeEventFilter(MouseEvent.MOUSE_CLICKED, closeMenuHandler);
    }
}
