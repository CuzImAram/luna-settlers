package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "discardResources.fxml")
public class DiscardResourcesComponent extends StackPane {

    public static final AppLogger log = AppLogger.of(DiscardResourcesComponent.class);

    @FXML
    public HBox discardPane;
    @FXML
    public VBox resourceContainer;
    @FXML
    public Button discardButton;
    @FXML
    public Button randomShuffleButton;

    @Param("parentOverlay")
    StackPane overlayPane;

    @Inject
    public DiscardResourcesComponent() {
    }

    @OnRender
    public void render() {
        log.info("DiscardResourcesController", "DiscardResourcesComponent rendered.");
        overlayPane.getChildren().add(this);

    }

    @OnDestroy
    public void destroy() {
        log.info("DiscardResourcesController", "DiscardResourcesComponent destroyed.");
    }
}
