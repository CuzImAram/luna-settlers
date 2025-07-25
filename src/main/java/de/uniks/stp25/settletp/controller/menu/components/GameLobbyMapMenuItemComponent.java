package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.MapTemplate;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.GameCache;
import de.uniks.stp25.settletp.services.MapTemplateCache;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.MapTemplateUtil;
import java.util.Objects;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.constructs.ReusableItemComponent;
import org.fulib.fx.controller.Subscriber;
import org.jetbrains.annotations.NotNull;

@Component(view = "GameLobbyMapMenuItemComponent.fxml")
public class GameLobbyMapMenuItemComponent extends StackPane implements
    ReusableItemComponent<MapTemplate> {
    /* __________ Logger __________ */
    public static final AppLogger log = AppLogger.of(GameLobbyMapMenuItemComponent.class);

    /* __________ FXML Elements __________ */
    @FXML
    public ImageView mapImage;
    @FXML
    public Label mapNameLabel;
    @FXML
    public HBox mapBox;

    /* __________ Injects __________ */
    @Inject
    TokenProvider tokenProvider;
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
    @Param("mapTemplateCache")
    public MapTemplateCache mapTemplateCache;
    @Param("mapTemplateList")
    public javafx.collections.ObservableList<MapTemplate> mapTemplateList;
    @Param("parentComponent")
    public GameLobbyMapMenuComponent parentComponent;

    /* __________ Vars __________ */
    private final Image fallbackImage = new Image(Objects.requireNonNull(
        getClass().getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/icons/map_fallback.png")));

    private boolean isSelected = false;

    /* __________ Constructor __________ */

    /**
     * Constructor injected by Dagger.
     */
    @Inject
    public GameLobbyMapMenuItemComponent() {
    }

    /* __________ Methods __________ */

    @OnRender
    public void onRender() {
        // Set up click handler for the mapBox
        mapBox.setOnMouseClicked(event -> handleMapBoxClick());

        // Initialize with default style
        updateSelectionStyle();
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }

    /**
     * Handles click events on the map box.
     */
    private void handleMapBoxClick() {
        if (mapTemplate == null || parentComponent == null) {
            return;
        }

        // Determine current selection state and perform opposite action
        boolean currentlySelected = parentComponent.isMapSelected(mapTemplate);

        if (currentlySelected) {
            // Deselect the map
            parentComponent.deselectMap(mapTemplate);
        } else {
            // Try to select the map
            parentComponent.selectMap(mapTemplate);
        }

        // Update internal state and UI to reflect the change
        isSelected = parentComponent.isMapSelected(mapTemplate);
        updateSelectionStyle();
    }

    /**
     * Updates the visual style based on selection state (immediate, already on FX thread).
     */
    private void updateSelectionStyleImmediate() {
        if (mapBox == null) {
            return;
        }

        mapBox.getStyleClass().removeAll("map-box", "map-box-selected");

        if (isSelected) {
            mapBox.getStyleClass().add("map-box-selected");
        } else {
            mapBox.getStyleClass().add("map-box");
        }
    }

    /**
     * Updates the visual style based on selection state.
     */
    private void updateSelectionStyle() {
        Platform.runLater(this::updateSelectionStyleImmediate);
    }

    // ---------------------------------------------------------------------
    // ReusableItemComponent Implementation
    // ---------------------------------------------------------------------

    /**
     * Called by fulibFx when this UI instance should display another Map. We refresh the UI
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

        // Reset selection state when switching items
        isSelected = parentComponent != null && parentComponent.isMapSelected(item);
        updateSelectionStyle();

        // Refresh map image and name via cache / REST
        if (mapTemplateCache != null && mapTemplateCache.initializedProperty().get()) {
            mapTemplateCache.templates.stream()
                .filter(m -> m._id().equals(item._id()))
                .findFirst()
                .ifPresentOrElse(
                    m -> updateMapIconAndName(m.name(), m.icon()),
                    // Fallback: use the item's own data if not found in cache
                    () -> updateMapIconAndName(item.name(), item.icon())
                );
        } else {
            // If cache is not initialized, use the item's own data
            updateMapIconAndName(item.name(), item.icon());
        }
    }

    private void updateMapIconAndName(String name, String icon) {
        Platform.runLater(() -> {
            if (name != null) {
                mapNameLabel.setText(name);
            } else {
                mapNameLabel.setText("Unknown Map");
            }

            if (icon != null) {
                mapImage.setImage(MapTemplateUtil.loadMapTemplate(icon, 256, 256));
            } else {
                mapImage.setImage(fallbackImage);
            }
        });
    }
}
