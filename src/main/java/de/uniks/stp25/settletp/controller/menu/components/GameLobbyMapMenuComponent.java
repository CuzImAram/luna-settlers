package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.MapTemplateCache;
import de.uniks.stp25.settletp.services.rest.MapTemplatesService;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Map;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;

@Component(view = "GameLobbyMapMenuComponent.fxml")
public class GameLobbyMapMenuComponent extends StackPane {
    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(GameLobbyMapMenuComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public Button confirmButton;
    @FXML
    public TilePane itemListPane;

    /* __________ Injects __________ */
    @Inject TokenProvider tokenProvider;
    @Inject
    public Provider<GameLobbyMapMenuItemComponent> mapMenuItemComponentProvider;
    @Inject
    public FxFor fxFor;


    /* __________ Params __________ */
    @Param("overlayPane")
    StackPane overlayPane;
    @Param("subscriber")
    public Subscriber subscriber;
    @Param("gameCache")
    public GameCache gameCache;
    @Param("mapTemplateCache")
    public MapTemplateCache mapTemplateCache;
    @Param("mapTemplateList")
    public ObservableList<MapTemplate> mapTemplateList;
    /* __________ Vars __________ */



    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public GameLobbyMapMenuComponent() {
    }

    /* __________ Methods __________ */
    @OnRender
    public void renderMapList() {
        // Ensure TilePane fills the ScrollPane viewport
        itemListPane.prefWidthProperty().unbind();
        itemListPane.prefWidthProperty().bind(this.widthProperty());
        itemListPane.prefHeightProperty().unbind();
        itemListPane.prefHeightProperty().bind(this.heightProperty());
        itemListPane.getChildren().clear();
        itemListPane.getChildren().clear();
        try {
            Disposable disposable = fxFor.of(
                    itemListPane,
                    mapTemplateList,
                    mapMenuItemComponentProvider,
                    Map.of(
                        "overlayPane", overlayPane,
                        "gameCache", gameCache,
                        "subscriber", subscriber,
                        "mapTemplateCache", mapTemplateCache,
                        "mapTemplateList", mapTemplateList
                    ),
                    (node, template) ->
                        log.info("GameLobby", "Adding template: {}", template)
                )
                .disposable();
            subscriber.subscribe(disposable);
        } catch (Exception e) {
            log.error("GameLobby", "FxFor failed, falling back to manual map list render", e);
            // Fallback: simple manual add of all current players
            for (MapTemplate t : mapTemplateList) {
                GameLobbyMapMenuItemComponent comp = mapMenuItemComponentProvider.get();
                comp.mapTemplate = t;
                comp.gameCache = gameCache;
                comp.mapTemplateList = mapTemplateList;
                comp.subscriber = subscriber;
                comp.tokenProvider = tokenProvider;
                comp.overlayPane = overlayPane;
                comp.renderMapTemplate();
                itemListPane.getChildren().add(comp);
            }
        }
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }
}
