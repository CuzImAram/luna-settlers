package de.uniks.stp25.settletp.controller.menu.components;

import dagger.Reusable;
import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.Member;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.MapTemplateCache;
import de.uniks.stp25.settletp.services.UserCache;
import de.uniks.stp25.settletp.services.rest.MapTemplatesService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarUtil;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Map;
import java.util.Objects;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.TilePane;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.ReusableItemComponent;
import org.fulib.fx.constructs.forloop.FxFor;
import org.fulib.fx.controller.Subscriber;
import org.jetbrains.annotations.NotNull;

@Component(view = "GameLobbyMapMenuItemComponent.fxml")
public class GameLobbyMapMenuItemComponent extends StackPane implements
    ReusableItemComponent<MapTemplate> {
    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(GameLobbyMapMenuItemComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public Button confirmButton;
    @FXML
    public TilePane itemListPane;
    @FXML
    public ImageView mapImage;
    @FXML
    public Label mapNameLabel;

    /* __________ Injects __________ */
    @Inject
    TokenProvider tokenProvider;
    @Inject
    public MapTemplatesService mapTemplatesService;
    @Inject
    public WebSocketBus webSocketBus;

    /* __________ Params __________ */
    @Param("overlayPane")
    StackPane overlayPane;
    @Param("gameCache")
    public GameCache gameCache;
    @Param("subscriber")
    public Subscriber subscriber;
    @Param("mapTemplate")
    public MapTemplate mapTemplate;
    @Param("mapTemplateList")
    public javafx.collections.ObservableList<MapTemplate> mapTemplateList;
    /* __________ Vars __________ */
    public MapTemplateCache mapTemplateCache;
    private final Image fallbackImage = new Image(Objects.requireNonNull(
        getClass().getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/icons/map_fallback.png")));


    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public GameLobbyMapMenuItemComponent() {
    }

    /* __________ Methods __________ */
    @OnInit
    public void initMapTemplateCache() {
        this.mapTemplateCache = new MapTemplateCache(
            mapTemplatesService,
            subscriber,
            webSocketBus.mapTemplateEvents(mapTemplateEvent -> true));

    }

    @OnRender(1)
    public void renderMapTemplate() {
        log.info("GameLobby", "Render map for {}", mapTemplate._id());
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

    // ---------------------------------------------------------------------
    // ReusableItemComponent Implementation
    // ---------------------------------------------------------------------

    /**
     * Called by fulibFx when this UI instance should display another Member. We refresh the UI
     * based on the new data instead of creating a brand-new component – avoiding flicker and extra
     * allocations.
     */
    @Override
    public void setItem(@NotNull MapTemplate item) {
        // If the same item -> nothing to do
        if (item == this.mapTemplate || this.mapTemplate != null && item._id()
            .equals(this.mapTemplate._id())) {
            return;
        }

        // Update reference and refresh visuals
        this.mapTemplate = item;

        // Refresh map image and name via cache / REST
        if (mapTemplateCache != null && mapTemplateCache.initializedProperty().get()) {
            mapTemplateCache.templates.stream()
                .filter(m -> m._id().equals(item._id()))
                .findFirst()
                .ifPresent(m -> updateMapIconAndName(m.name(), m.icon()));
        }
    }

    private void updateMapIconAndName(String name, String icon) {
        if (name != null) {
            mapNameLabel.setText(name);
        } else {
            mapNameLabel.setText("Unknown Map");
        }

        if (icon != null) {
            mapImage.setImage(AvatarUtil.loadAvatar(icon, 256, 256));
        } else {
            mapImage.setImage(fallbackImage);
        }
    }
}
