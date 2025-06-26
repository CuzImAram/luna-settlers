package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Map;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "DiscardComponent.fxml")
public class DiscardComponent extends StackPane {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(DiscardComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public HBox discardPane;
    @FXML
    public HBox resourceContainer;
    @FXML
    public Button discardButton;
    @FXML
    public Button randomShuffleButton;

    /* __________ Injects __________ */
    @Inject
    App app;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public ActiveGameService activeGameService;
    @Inject
    public Provider<DiscardResourceComponent> discardResourceProvider;

    /* __________ Params __________ */
    @Param("parentOverlay")
    StackPane overlayPane;

    /* __________ Vars __________ */
    DiscardResourceComponent foodComponent;
    DiscardResourceComponent biofiberComponent;
    DiscardResourceComponent carbonfiberComponent;
    DiscardResourceComponent alloysComponent;
    DiscardResourceComponent heliumComponent;

    /* __________ Constructor __________ */
    @Inject
    public DiscardComponent() {
    }

    /* __________ Methods __________ */
    @OnRender
    public void render() {
        log.info("DiscardResourcesController", "DiscardResourcesComponent rendered.");
        resourceContainer.getChildren().clear();

        addResourceComponent(foodComponent, Resources.GRAIN);
        addResourceComponent(biofiberComponent, Resources.WOOL);
        addResourceComponent(carbonfiberComponent, Resources.LUMBER);
        addResourceComponent(alloysComponent, Resources.BRICK);
        addResourceComponent(heliumComponent, Resources.ORE);


        overlayPane.getChildren().add(this);
    }

    /* __________ Helper __________ */
    public void addResourceComponent(DiscardResourceComponent component, Resources resource) {
        component = discardResourceProvider.get();
        component = app.initAndRender(
            component,
            Map.of("resource", resource)
        );
        resourceContainer.getChildren().add(component);
    }

    /* __________ Destroy __________ */
    @OnDestroy
    public void destroy() {
        log.info("DiscardResourcesController", "DiscardResourcesComponent destroyed.");
    }
}
