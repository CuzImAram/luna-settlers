package de.uniks.stp25.settletp.controller.menu.components;

import static de.uniks.stp25.settletp.Constants.DEV_MODE;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.Game;
import de.uniks.stp25.settletp.model.GameSetting;
import de.uniks.stp25.settletp.model.GameSettings;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.BoardGeometryService;
import de.uniks.stp25.settletp.services.rest.GameService;
import de.uniks.stp25.settletp.util.AppLogger;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Component(view = "GameSettingsComponent.fxml")
public class GameSettingsComponent extends VBox {

    public static final AppLogger log = AppLogger.of(GameSettingsComponent.class);

    @Inject
    public App app;
    @Inject
    public GameService gameService;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public Subscriber subscriber;

    @FXML
    public Button chooseMapButton;
    @FXML
    private ImageView roll7CheckboxIcon;
    @FXML
    public HBox roll7Box;

    private final Map<GameSetting, SettingsSliderComponent> settingsController = Map.of(
        GameSetting.MAP_RADIUS, new SettingsSliderComponent(), GameSetting.VICTORY_POINTS,
        new SettingsSliderComponent(), GameSetting.STARTING_RESOURCES,
        new SettingsSliderComponent());
    public GameSettings gameSettings = new GameSettings(2, 10, null, true, 0);

    @Param("game")
    public Game game;
    @Param("mapContainer")
    public HBox mapContainer;
    @Param("startGameButton")
    public Button startGameButton;

    public Boolean isHost() {
        return game.owner().equals(tokenProvider.getCurrentUser()._id());
    }

    @Inject // for dagger
    public GameSettingsComponent() {
    }

    @OnRender
    public void render() {

        // Initialize controls with current settings
        updateRoll7Checkbox(gameSettings.roll7());

        final Supplier<Boolean> isHost = this::isHost;
        final Supplier<Boolean> isMapRadiusLocked = this::areMapsOutForVoting;

        this.getChildren().addFirst(
            app.initAndRender(settingsController.get(GameSetting.STARTING_RESOURCES),
                Map.of("setting", GameSetting.STARTING_RESOURCES, "setValue",
                    (Consumer<Integer>) v -> {
                        this.gameSettings = new GameSettings(gameSettings.mapRadius(),
                            gameSettings.victoryPoints(), null, gameSettings.roll7(), v);
                        updateGameSettings();
                    }, "isHost", isHost)));

        this.getChildren().addFirst(
            app.initAndRender(settingsController.get(GameSetting.VICTORY_POINTS),
                Map.of("setting", GameSetting.VICTORY_POINTS, "setValue", (Consumer<Integer>) v -> {
                    this.gameSettings = new GameSettings(gameSettings.mapRadius(), v, null,
                        gameSettings.roll7(), gameSettings.startingResources());
                    updateGameSettings();
                }, "isHost", isHost)));
        this.getChildren().addFirst(
            app.initAndRender(settingsController.get(GameSetting.MAP_RADIUS),
                Map.of("setting", GameSetting.MAP_RADIUS, "setValue", (Consumer<Integer>) v -> {
                    this.gameSettings = new GameSettings(v, gameSettings.victoryPoints(), null,
                        gameSettings.roll7(), gameSettings.startingResources());
                    updateGameSettings();
                }, "isHost", isHost, "isLocked", isMapRadiusLocked)));

        // Hide the starting resources slider
        if (!DEV_MODE) {
            SettingsSliderComponent startingResourcesSlider = settingsController.get(GameSetting.STARTING_RESOURCES);
            if (startingResourcesSlider != null) {
                startingResourcesSlider.setVisible(false);
                startingResourcesSlider.setManaged(false);
            }
            roll7Box.setVisible(false);
            roll7Box.setManaged(false);
        }
    }

    public void updateGameSettings(GameSettings newSettings) {
        if (newSettings != null) {
            gameSettings = newSettings;
            settingsController.get(GameSetting.MAP_RADIUS).setSliderValue(newSettings.mapRadius());
            settingsController.get(GameSetting.VICTORY_POINTS)
                .setSliderValue(newSettings.victoryPoints());
            settingsController.get(GameSetting.STARTING_RESOURCES)
                .setSliderValue(newSettings.startingResources());

            // Update the Roll7 checkbox
            updateRoll7Checkbox(newSettings.roll7());

            // Update control states when settings change (for host changes)
            updateControlStates();
        }
    }

    private void updateGameSettings() {
        subscriber.subscribe(
            gameService.updateGame(game._id(), null, null, null, false,
                gameSettings));
        BoardGeometryService.BOARD_RADIUS = gameSettings.mapRadius();
    }

    /**
     * Determines if maps are currently out for voting.
     *
     * @return true if there are maps available for voting, false otherwise
     */
    private boolean areMapsOutForVoting() {
        // Check if there are any map select item components in the mapContainer
        for (javafx.scene.Node child : mapContainer.getChildren()) {
            if (child instanceof GameLobbyMapSelectItemComponent) {
                return true;
            }
        }
        return false;
    }

    /**
     * Handles the roll7 checkbox click event.
     */
    @FXML
    public void handleRoll7Checkbox() {
        if (!isHost()) {
            return; // Only host can change settings
        }

        boolean newRoll7 = !gameSettings.roll7();
        this.gameSettings = new GameSettings(gameSettings.mapRadius(), gameSettings.victoryPoints(),
            null, newRoll7, gameSettings.startingResources());
        updateRoll7Checkbox(newRoll7);
        updateGameSettings();
    }

    /**
     * Sets up event handlers for the new settings controls.
     */
    public void setupNewSettingsControls() {
        if (roll7CheckboxIcon != null) {
            // Icon is already clickable via FXML onMouseClicked
            roll7CheckboxIcon.setDisable(!isHost());
        }
    }

    /**
     * Updates the visual state of the roll7 checkbox.
     */
    private void updateRoll7Checkbox(boolean checked) {
        if (roll7CheckboxIcon != null) {
            roll7CheckboxIcon.setImage(new javafx.scene.image.Image(
                Objects.requireNonNull(
                    getClass().getResourceAsStream("/de/uniks/stp25/settletp/assets/icons/" +
                        (checked ? "checkbox-checked.png" : "checkbox-unchecked.png")))));
        }
    }

    /**
     * Updates the state of all settings controls based on whether the current user is the host.
     */
    public void updateControlStates() {
        boolean isCurrentHost = isHost();

        // Update the Roll7 checkbox state
        if (roll7CheckboxIcon != null) {
            roll7CheckboxIcon.setDisable(!isCurrentHost);
        }

        // Update all settings slider components disabled state
        for (SettingsSliderComponent sliderComponent : settingsController.values()) {
            if (sliderComponent != null) {
                sliderComponent.updateDisabledState();
            }
        }

        // Update other host-specific controls
        if (chooseMapButton != null) {
            chooseMapButton.setVisible(isCurrentHost);
        }

        if (startGameButton != null) {
            startGameButton.setVisible(isCurrentHost);
        }
    }

    public void dispose() {
        this.subscriber.dispose();
    }
}
