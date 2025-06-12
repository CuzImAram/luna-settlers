package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarCache;
import io.reactivex.rxjava3.core.Scheduler;
import java.util.Map;
import javafx.application.Platform;
import javafx.collections.ListChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Component(view = "HudComponent.fxml")
public class HudComponent extends HBox {

    public static final AppLogger log = AppLogger.of(HudComponent.class);

    @FXML
    public HBox hudBarBox;
    @FXML
    public Button chatButton;
    @FXML
    public ImageView chatIcon;
    @FXML
    public CheckBox toggleSoundButton;
    @FXML
    public ImageView profileImage;
    @FXML
    public Label username;
    @FXML
    public Label resourceFoodLabel;
    @FXML
    public Label resourceBiofiberLabel;
    @FXML
    public Label resourceCarbonfiberLabel;
    @FXML
    public Label resourceAlloysLabel;
    @FXML
    public Label resourceHeliumLabel;
    @FXML
    public Label structureHyperlaneLabel;
    @FXML
    public Label structureOutpostLabel;
    @FXML
    public Label structureStarbaseLabel;
    @FXML
    public Button burgerMenuButton;

    @Inject
    public Provider<BurgerMenuComponent> burgerMenuComponentProvider;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    App app;
    @Inject
    WebSocketBus webSocketBus;
    @Inject
    Subscriber subscriber;
    @Inject
    Scheduler fx_Scheduler;
    @Inject
    ActiveGameCache activeGameCache;

    @Param("parentOverlay")
    public StackPane parentStackPane;
    @Param("parent")
    public VBox parentVBox;

    @Inject
    HudComponent() {
    }

    @OnRender
    public void render() {
        parentVBox.getChildren().addFirst(this);
        subscribeToUserUpdates();
    }

    // --- Burger Menu and Sound Toggle Logic ---

    @OnRender(1)
    public void renderBurgerMenu() {
        BurgerMenuComponent burgerMenuComponent = burgerMenuComponentProvider.get();
        app.initAndRender(burgerMenuComponent, Map.of(
            "parent", parentStackPane,
            "button", burgerMenuButton
        ));
        burgerMenuComponent.prepare();
    }

    @OnRender(2)
    public void renderSoundToggle() {
        toggleSoundButton.setSelected(tokenProvider.isMuted());
        toggleSoundButton.setOnAction(this::handleSoundButton);
    }

    private void handleSoundButton(ActionEvent event) {
        boolean muted = toggleSoundButton.isSelected();
        tokenProvider.setMuted(muted);
        log.info("Sound toggled: {}", muted ? "Muted" : "Unmuted");
    }

    // --- Resource and Building Display Logic ---

    @OnRender(0) // Runs after other initial rendering
    public void renderPlayerResourcesAndStructures() {
        User currentUser = tokenProvider.getCurrentUser();
        if (currentUser != null) {
            updateResourcesForCurrentUser(currentUser._id());
        }

        // Listen to TokenProvider: if current user changes, update resources for the new user
        tokenProvider.currentUserProperty().addListener((obs, oldUser, newUser) -> {
            if (newUser != null) {
                updateResourcesForCurrentUser(newUser._id());
            } else {
                updateResourcesAndStructures(null); // Clear resources if no user
            }
        });

        // Listen to ActiveGameCache.getPlayers() for updates to any player.
        activeGameCache.getPlayers().addListener((ListChangeListener<Player>) c -> {
            User currentUserFromToken = tokenProvider.getCurrentUser(); // Re-fetch current user
            if (currentUserFromToken == null) {
                updateResourcesAndStructures(null); // Clear resources if no user
                // If user becomes null, avatar/name should also reflect this.
                // updateAvatarAndName will handle null user appropriately.
                Platform.runLater(() -> updateAvatarAndName(null));
                return;
            }
            String currentUserId = currentUserFromToken._id();
            boolean refreshNeeded = false;

            while (c.next()) {
                if (c.wasAdded() || c.wasReplaced()) {
                    for (Player p : c.getAddedSubList()) {
                        if (p.userId().equals(currentUserId)) {
                            refreshNeeded = true;
                            break;
                        }
                    }
                }
                if (refreshNeeded) break;

                if (c.wasRemoved()) {
                    for (Player p : c.getRemoved()) {
                        if (p.userId().equals(currentUserId)) {
                            refreshNeeded = true;
                            break;
                        }
                    }
                }
                if (refreshNeeded) break;
                // Check for updates in place - if player objects are mutated directly
                // (ActiveGameCache typically removes and re-adds for updates, so covered by wasReplaced)
                if (c.wasUpdated()) {
                    for (int i = c.getFrom(); i < c.getTo(); ++i) {
                        if (c.getList().get(i).userId().equals(currentUserId)) {
                            refreshNeeded = true;
                            break;
                        }
                    }
                }
                if (refreshNeeded) break;
            }

            if (refreshNeeded) {
                updateResourcesForCurrentUser(currentUserId);
                // Also trigger an update for avatar, name, and username color
                // updateAvatarAndName is already designed to fetch player color from cache
                Platform.runLater(() -> updateAvatarAndName(currentUserFromToken));
            }
        });
    }
    private void updateResourcesForCurrentUser(String userId) {
        if (userId == null) {
            updateResourcesAndStructures(null);
            return;
        }
        activeGameCache.getPlayers().stream()
            .filter(p -> p.userId().equals(userId))
            .findFirst()
            .ifPresentOrElse(
                this::updateResourcesAndStructures,
                () -> {
                    log.debug("Current user {} not found in active game players. Clearing resource display.", userId);
                    updateResourcesAndStructures(null);
                }
            );
    }

    private void updateResourcesAndStructures(Player player) {
        Platform.runLater(() -> {
            if (player != null && player.resources() != null && player.remainingBuildings() != null) {
                Map<Resources, Integer> res = player.resources();
                Map<BuildingEnum, Integer> buildings = player.remainingBuildings();

                resourceHeliumLabel.setText(String.valueOf(res.getOrDefault(Resources.ORE, 0)));
                resourceBiofiberLabel.setText(String.valueOf(res.getOrDefault(Resources.WOOL, 0)));
                resourceCarbonfiberLabel.setText(String.valueOf(res.getOrDefault(Resources.LUMBER, 0)));
                resourceAlloysLabel.setText(String.valueOf(res.getOrDefault(Resources.BRICK, 0)));
                resourceFoodLabel.setText(String.valueOf(res.getOrDefault(Resources.GRAIN, 0)));

                structureHyperlaneLabel.setText(String.valueOf(buildings.getOrDefault(BuildingEnum.ROAD, 0)));
                structureOutpostLabel.setText(String.valueOf(buildings.getOrDefault(BuildingEnum.SETTLEMENT, 0)));
                structureStarbaseLabel.setText(String.valueOf(buildings.getOrDefault(BuildingEnum.CITY, 0)));
            } else {
                // Set to "0" if player or their data is null
                resourceHeliumLabel.setText("0");
                resourceBiofiberLabel.setText("0");
                resourceCarbonfiberLabel.setText("0");
                resourceAlloysLabel.setText("0");
                resourceFoodLabel.setText("0");

                structureHyperlaneLabel.setText("0");
                structureOutpostLabel.setText("0");
                structureStarbaseLabel.setText("0");
            }
        });
    }

    // --- Avatar and Name Display Logic ---

    @OnRender(1)
    public void renderAvatarAndNameHud() {
        updateAvatarAndName(tokenProvider.getCurrentUser());

        tokenProvider.currentUserProperty().addListener((obs, oldUser, newUser) -> {
            Platform.runLater(() -> updateAvatarAndName(newUser));
        });
    }

    private void updateAvatarAndName(User user) {
        username.setText(user != null && user.name() != null ? user.name() : "Guest");
        profileImage.setImage(user != null ? AvatarCache.get(user.avatar(), 64, 64) : null);

        if (user != null) {
            String userId = user._id();
            if (activeGameCache != null && activeGameCache.getPlayers() != null) {
                activeGameCache.getPlayers().stream()
                    .filter(p -> p.userId().equals(userId))
                    .findFirst()
                    .ifPresentOrElse(
                        player -> {
                            if (player.color() != null && !player.color().isEmpty()
                                    && player.color().matches("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$")) {
                                String colorStyle = "-fx-text-fill: " + player.color() + ";";
                                username.setStyle(colorStyle);
                            } else {
                                username.setStyle("");
                            }
                        },
                        () -> {
                            log.warn("HUD", "Player with userId {} not found in active game players. Keeping default text color.", userId);
                            username.setStyle("");
                        }
                    );
            } else {
                username.setStyle("");
            }
        } else {
            username.setStyle("");
        }
    }

    private void subscribeToUserUpdates() {
        if (tokenProvider.getCurrentUser() == null) {
            return;
        }

        var userEventsObservable = webSocketBus.userEvents(userEvent ->
            userEvent.data() != null &&
                tokenProvider.getCurrentUser() != null &&
                userEvent.data()._id().equals(tokenProvider.getCurrentUser()._id()) &&
                userEvent.event().endsWith("updated")
        );

        if (userEventsObservable != null) {
            subscriber.subscribe(userEventsObservable
                .observeOn(fx_Scheduler)
                .subscribe(
                    userEvent -> {
                        log.info("WebSocket user update received for current user: {}", userEvent.data().name());
                        Platform.runLater(() -> updateAvatarAndName(userEvent.data()));
                    },
                    error -> log.error("Error in HudComponent user update listener", String.valueOf(error))
                )
            );
        }
    }

    // --- Destroy Logic ---

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }
}
