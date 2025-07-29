package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.*;
import de.uniks.stp25.settletp.model.token.*;
import de.uniks.stp25.settletp.services.*;
import de.uniks.stp25.settletp.util.*;
import io.reactivex.rxjava3.disposables.*;
import java.util.*;
import java.util.Map;
import javafx.collections.*;
import javafx.fxml.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javax.inject.*;
import org.fulib.fx.annotation.controller.*;
import org.fulib.fx.annotation.event.*;
import org.fulib.fx.annotation.param.*;
import org.fulib.fx.constructs.forloop.*;
import org.fulib.fx.controller.*;

@Component(view = "GameLobbyMapMenuComponent.fxml")
public class GameLobbyMapMenuComponent extends StackPane {

    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(GameLobbyMapMenuComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public Button confirmButton;
    @FXML
    public TilePane mapItemListPane;
    @FXML
    public Label messageLabel;

    /* __________ Injects __________ */
    @Inject
    TokenProvider tokenProvider;
    @Inject
    public Provider<GameLobbyMapMenuItemComponent> mapMenuItemComponentProvider;
    @Inject
    public FxFor fxFor;


    /* __________ Params __________ */
    @Param("overlayPane")
    public StackPane overlayPane;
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
        mapTemplateList.sort((m1, m2) -> m2.createdAt().compareTo(m1.createdAt()));
        // Ensure TilePane fills the ScrollPane viewport
        mapItemListPane.prefWidthProperty().unbind();
        mapItemListPane.prefWidthProperty().bind(this.widthProperty());
        mapItemListPane.prefHeightProperty().unbind();
        mapItemListPane.prefHeightProperty().bind(this.heightProperty());
        mapItemListPane.getChildren().clear();
        mapItemListPane.getChildren().clear();
        try {
            Disposable disposable = fxFor.of(
                    mapItemListPane,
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
            log.error("GameLobby", "FxFor failed", e);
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
        log.info("GameLobby", "Selected map: {} (Total: {})", mapTemplate.name(),
            selectedMaps.size());
        return true;
    }

    /**
     * Deselects a map template.
     */
    public void deselectMap(MapTemplate mapTemplate) {
        selectedMaps.remove(mapTemplate);
        messageLabel.setVisible(false); // Hide any error message
        log.info("GameLobby", "Deselected map: {} (Total: {})", mapTemplate.name(),
            selectedMaps.size());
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
