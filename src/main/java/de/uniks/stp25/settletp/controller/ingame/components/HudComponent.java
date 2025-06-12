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
        // subscribeToUserObjectUpdates(); // Renamed from subscribeToUserUpdates, called in renderAvatarAndName
    }

    @OnRender(1) // Adjust order as necessary, ensuring it's different from other @OnRender methods
    public void renderBurgerMenu() {
        BurgerMenuComponent burgerMenuComponent = burgerMenuComponentProvider.get();
        app.initAndRender(burgerMenuComponent, Map.of(
            "parent", parentStackPane,
            "button", burgerMenuButton
        ));
        burgerMenuComponent.prepare();
    }

    @OnRender(1)
    public void renderAvatarAndName() {
        User initialUser = tokenProvider.getCurrentUser();
        updateAvatarAndName(initialUser); // Initial display

        // Listen to TokenProvider for current user changes (login/logout)
        tokenProvider.currentUserProperty().addListener((obs, oldUser, newUser) -> {
            Platform.runLater(() -> {
                updateAvatarAndName(newUser);
                if (newUser != null) {
                    subscribeToUserObjectUpdates(newUser._id()); // Re-subscribe for new user's direct updates
                } else {
                    subscriber.dispose(); // Or a more targeted disposal if subscriber manages more
                }
            });
        });

        // Initial subscription for User object updates if a user is already logged in
        if (initialUser != null) {
            subscribeToUserObjectUpdates(initialUser._id());
        }
    }

    @OnRender(0) // Adjust order
    public void renderPlayerResourcesAndStructures() {
        User currentUser = tokenProvider.getCurrentUser();
        if (currentUser != null) {
            updateResources(currentUser._id());
        }

        // Listen to TokenProvider: if current user changes, update resources for the new user
        tokenProvider.currentUserProperty().addListener((obs, oldUser, newUser) -> {
            if (newUser != null) {
                updateResources(newUser._id());
            } else {
                updateResourcesAndStructures(null); // Clear resources if no user
            }
        });

        // Listen to ActiveGameCache.getPlayers() for updates to any player.
        activeGameCache.getPlayers().addListener((ListChangeListener<Player>) c -> {
            if (currentUser == null) {
                updateResourcesAndStructures(null); // No current user, clear display
                return;
            }
            String currentUserId = currentUser._id();
            boolean refreshNeeded = false;

            while (c.next()) {
                // Check if added players include the current user or if the list was wholly replaced
                if (c.wasAdded() || c.wasReplaced()) {
                    for (Player p : c.getAddedSubList()) {
                        if (p.userId().equals(currentUserId)) {
                            refreshNeeded = true;
                            break;
                        }
                    }
                }
                if (refreshNeeded) break;

                // Check if removed players include the current user
                if (c.wasRemoved()) {
                    for (Player p : c.getRemoved()) {
                        if (p.userId().equals(currentUserId)) {
                            refreshNeeded = true; // Current player removed or part of a replacement
                            break;
                        }
                    }
                }
                if (refreshNeeded) break;
                 // Check for updates in place - if player objects are mutated directly
                // However, ActiveGameCache removes and re-adds, so wasAdded/wasRemoved should cover updates.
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
                updateResources(currentUserId);
            }
        });
    }

    private void updateAvatarAndName(User user) {
        Platform.runLater(() -> {
            if (user != null) {
                username.setText(user.name() != null ? user.name() : "Guest");
                if (user.avatar() != null && !user.avatar().isEmpty()) {
                    profileImage.setImage(AvatarCache.get(user.avatar(), 64, 64));
                } else {
                    profileImage.setImage(null); // Or a default avatar
                }
            } else {
                username.setText("Guest");
                profileImage.setImage(null); // Or a default avatar
            }
        });
    }

    private void updateResources(String userId) {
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
        });
    }

    // Renamed and modified to take userId for specific subscription
    private void subscribeToUserObjectUpdates(String currentUserIdToSubscribe) {
        if (currentUserIdToSubscribe == null) {
            return;
        }
        // Dispose previous user-specific subscription if any (more robust handling needed if subscriber manages multiple)
        // For simplicity, assuming this is the main user-specific subscription here or subscriber.dispose() is managed carefully.

        var userEventsObservable = webSocketBus.userEvents(userEvent ->
            userEvent.data() != null &&
            currentUserIdToSubscribe.equals(userEvent.data()._id()) &&
            userEvent.event().endsWith("updated")
        );

        if (userEventsObservable != null) {
            subscriber.subscribe(userEventsObservable // Make sure to manage this subscription's lifecycle
                .observeOn(fx_Scheduler)
                .subscribe(
                    userEvent -> {
                        log.info("WebSocket User object update received for current user: {}", userEvent.data().name());
                        updateAvatarAndName(userEvent.data());
                    },
                    error -> log.error("Error in HudComponent User object update listener", String.valueOf(error))
                )
            );
        }
    }

    @OnRender(1)
    public void renderSoundToggle() {
        toggleSoundButton.setSelected(tokenProvider.isMuted());
        toggleSoundButton.setOnAction(this::handleSoundButton);
    }

    private void handleSoundButton(ActionEvent event) {
        boolean muted = toggleSoundButton.isSelected();
        tokenProvider.setMuted(muted);
        log.info("Sound toggled: {}", muted ? "Muted" : "Unmuted");
    }

    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }
}
