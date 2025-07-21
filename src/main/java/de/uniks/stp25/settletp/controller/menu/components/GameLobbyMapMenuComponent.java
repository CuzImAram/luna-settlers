package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.MapTemplateCache;
import de.uniks.stp25.settletp.util.AppLogger;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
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
    @FXML
    public Label messageLabel;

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
    private final List<MapTemplate> selectedMaps = new ArrayList<>();
    private static final int MAX_SELECTION = 3;
    private Runnable onConfirmCallback;

    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public GameLobbyMapMenuComponent() {
    }

    /* __________ Methods __________ */

    @OnRender
    public void onRender() {
        // Initialize message label as hidden
        messageLabel.setVisible(false);

        // Set up confirm button action
        confirmButton.setOnAction(event -> onConfirmSelection());

        renderMapList();
    }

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
                        "mapTemplateList", mapTemplateList,
                        "parentComponent", this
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
                comp.parentComponent = this;
                itemListPane.getChildren().add(comp);
            }
        }
    }

    /**
     * Attempts to select a map template. Returns true if successful, false if limit reached.
     */
    public boolean selectMap(MapTemplate mapTemplate) {
        if (selectedMaps.contains(mapTemplate)) {
            return true; // Already selected
        }

        if (selectedMaps.size() >= MAX_SELECTION) {
            // Show error message
            messageLabel.setText("You can only choose up to three maps.");
            messageLabel.setVisible(true);
            return false;
        }

        selectedMaps.add(mapTemplate);
        messageLabel.setVisible(false); // Hide any previous error message
        log.info("GameLobby", "Selected map: {} (Total: {})", mapTemplate.name(), selectedMaps.size());
        return true;
    }

    /**
     * Deselects a map template.
     */
    public void deselectMap(MapTemplate mapTemplate) {
        selectedMaps.remove(mapTemplate);
        messageLabel.setVisible(false); // Hide any error message
        log.info("GameLobby", "Deselected map: {} (Total: {})", mapTemplate.name(), selectedMaps.size());
    }

    /**
     * Checks if a map template is currently selected.
     */
    public boolean isMapSelected(MapTemplate mapTemplate) {
        return selectedMaps.contains(mapTemplate);
    }

    public void setOnConfirmCallback(Runnable callback) {
        this.onConfirmCallback = callback;
    }

    /**
     * Gets the list of currently selected maps.
     */
    public List<MapTemplate> getSelectedMaps() {
        return new ArrayList<>(selectedMaps);
    }

    /**
     * Called when the confirm button is clicked.
     */
    private void onConfirmSelection() {
        log.info("GameLobby", "Confirmed selection of {} maps:", selectedMaps.size());
        for (MapTemplate map : selectedMaps) {
            log.info("GameLobby", "  - {}", map.name());
        }

        if (onConfirmCallback != null) {
            onConfirmCallback.run();
        }

        overlayPane.getChildren().remove(this);
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }
}
