package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.ResourceDetail;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarCache;
import io.reactivex.rxjava3.core.Scheduler;
import java.util.List;
import java.util.Map;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.util.Duration;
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

    // _______ FXML Elements _____________
    @FXML
    public Button chatButton;
    private ChatComponent chatComponent;
    private final Popup chatPopup = new Popup();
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
    @FXML
    public HBox structureOutpostHbox;
    @FXML
    public HBox structureHyperlaneHbox;
    @FXML
    public HBox structureStarbaseHbox;

    // _______ Injects _____________
    @Inject
    public Provider<BurgerMenuComponent> burgerMenuComponentProvider;
    @Inject
    public Provider<ChatComponent> chatComponentProvider;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public App app;
    @Inject
    public WebSocketBus webSocketBus;
    @Inject
    public Subscriber subscriber;
    @Inject
    public Scheduler fx_Scheduler;
    @Inject
    public ActiveGameCache activeGameCache;

    // _______ Params _____________
    @Param("parentOverlay")
    public StackPane parentStackPane;
    @Param("parent")
    public VBox parentVBox;
    @Param("activeGameService")
    public ActiveGameService activeGameService;
    private final PauseTransition chatTimer = new PauseTransition(Duration.seconds(10));

    /**
     * Constructor for HudComponent. Injected by Dagger.
     */
    @Inject
    HudComponent() {
    }

    /**
     * Called when the component is rendered. Adds the HUD to the parent VBox and subscribes to user
     * updates.
     */
    @OnRender
    public void render() {
        parentVBox.getChildren().addFirst(this);
        subscribeToUserUpdates();
    }

    // _____ Burger Menu and Sound Toggle Logic _____

    /**
     * Renders the burger menu component.
     */
    @OnRender(1)
    public void renderBurgerMenu() {
        BurgerMenuComponent burgerMenuComponent = burgerMenuComponentProvider.get();
        app.initAndRender(burgerMenuComponent,
            Map.of("parent", parentStackPane, "button", burgerMenuButton));
        burgerMenuComponent.prepare();
    }

    /**
     * Renders the sound toggle button and sets its initial state.
     */
    @OnRender(2)
    public void renderSoundToggle() {
        toggleSoundButton.setSelected(tokenProvider.isMuted());
        toggleSoundButton.setOnAction(this::handleSoundButton);
    }

    // Handles the action of the sound toggle button.
    private void handleSoundButton(ActionEvent event) {
        boolean muted = toggleSoundButton.isSelected();
        tokenProvider.setMuted(muted);
        log.info("Sound toggled: {}", muted ? "Muted" : "Unmuted");
    }

    // _____ Resource and Building Display Logic _____

    /**
     * Renders the player's resources and structures. Sets up listeners to update the display when
     * player data changes.
     */
    @OnRender(0)
    public void renderPlayerResourcesAndStructures() {
        // Listen to ActiveGameCache.currentPlayerProperty for updates to the current player
        activeGameCache.currentPlayerProperty().addListener((obs, oldPlayer, newPlayer) -> {
            updateResourcesAndStructures(newPlayer);
            // Also update avatar and name when the current player object changes,
            // as it might contain updated color or be null.
            User currentUserFromToken = tokenProvider.getCurrentUser();
            if (currentUserFromToken != null && newPlayer != null && currentUserFromToken._id()
                .equals(newPlayer.userId())) {
                updateAvatarAndName(
                    currentUserFromToken); // User object for avatar/name, Player for color via this method
            } else if (newPlayer == null) {
                updateAvatarAndName(
                    null); // Player is null, so user context for avatar/name is also gone
            }
        });

        // Initial display based on the current player from the cache
        updateResourcesAndStructures(activeGameCache.currentPlayerProperty().get());
        // Initial avatar/name update based on current token and player color
        User initialUser = tokenProvider.getCurrentUser();
        if (initialUser != null) {
            updateAvatarAndName(initialUser);
        }
    }

    // Updates the display of resources and structures based on player data.
    private void updateResourcesAndStructures(Player player) {
        Platform.runLater(() -> {
            if (player != null && player.resources() != null
                && player.remainingBuildings() != null) {
                Map<Resources, Integer> res = player.resources();
                Map<BuildingEnum, Integer> buildings = player.remainingBuildings();

                resourceHeliumLabel.setText(String.valueOf(res.getOrDefault(Resources.ORE, 0)));
                resourceBiofiberLabel.setText(String.valueOf(res.getOrDefault(Resources.WOOL, 0)));
                resourceCarbonfiberLabel.setText(
                    String.valueOf(res.getOrDefault(Resources.LUMBER, 0)));
                resourceAlloysLabel.setText(String.valueOf(res.getOrDefault(Resources.BRICK, 0)));
                resourceFoodLabel.setText(String.valueOf(res.getOrDefault(Resources.GRAIN, 0)));

                structureHyperlaneLabel.setText(
                    String.valueOf(buildings.getOrDefault(BuildingEnum.ROAD, 0)));
                structureOutpostLabel.setText(
                    String.valueOf(buildings.getOrDefault(BuildingEnum.SETTLEMENT, 0)));
                structureStarbaseLabel.setText(
                    String.valueOf(buildings.getOrDefault(BuildingEnum.CITY, 0)));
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

    // ___ Avatar and Name Display Logic _____

    /**
     * Renders the avatar and name in the HUD. Sets up a listener to update the display when the
     * current user changes.
     */
    @OnRender(1)
    public void renderAvatarAndNameHud() {
        tokenProvider.currentUserProperty().addListener((obs, oldUser, newUser) -> {
            Platform.runLater(() -> {
                updateAvatarAndName(newUser);
                // If the user logs out/in, the currentPlayer in ActiveGameCache will also update,
                // which will trigger its own listener in renderPlayerResourcesAndStructures.
            });
        });
    }

    // Updates the avatar and username display.
    private void updateAvatarAndName(User user) {
        username.setText(user != null && user.name() != null ? user.name() : "Guest");
        profileImage.setImage(user != null ? AvatarCache.get(user.avatar(), 64, 64) : null);

        Player currentPlayer = activeGameCache.currentPlayerProperty().get();
        if (currentPlayer != null && user != null && currentPlayer.userId().equals(user._id())) {
            if (currentPlayer.color() != null && !currentPlayer.color().isEmpty()
                && currentPlayer.color().matches("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$")) {
                String colorStyle = "-fx-text-fill: " + currentPlayer.color() + ";";
                username.setStyle(colorStyle);
            } else {
                username.setStyle(""); // Reset to default if no color or invalid
            }
        } else {
            username.setStyle(""); // Reset to default if no current player or user mismatch
        }
    }

    // Subscribes to WebSocket events for user updates.
    private void subscribeToUserUpdates() {
        if (tokenProvider.getCurrentUser() == null) {
            return;
        }

        var userEventsObservable = webSocketBus.userEvents(
            userEvent -> userEvent.data() != null && tokenProvider.getCurrentUser() != null
                && userEvent.data()._id().equals(tokenProvider.getCurrentUser()._id())
                && userEvent.event().endsWith("updated"));

        if (userEventsObservable != null) {
            subscriber.subscribe(
                userEventsObservable.observeOn(fx_Scheduler).subscribe(userEvent -> {
                    log.info("WebSocket user update received for current user: {}",
                        userEvent.data().name());
                    Platform.runLater(() -> updateAvatarAndName(userEvent.data()));
                }, error -> log.error("Error in HudComponent user update listener",
                    String.valueOf(error))));
        }
    }

    // ___ Tooltip Initialization for Structures ___

    //TODO: ADD SERVER RESOURCE COUNT

    /**
     * Initializes the tooltips for structure HBoxes.
     */
    @OnRender(3)
    public void initializePopUp() {
        setupStructuredTooltip(structureOutpostHbox, activeGameService.getOutpostResources());
        setupStructuredTooltip(structureHyperlaneHbox, activeGameService.getHyperlaneResources());
        setupStructuredTooltip(structureStarbaseHbox, activeGameService.getStarbaseResources());
    }

    /**
     * Helper method to create and install a structured tooltip on a target HBox. The tooltip
     * content consists of multiple resource lines (image + label) stacked vertically.
     *
     * @param targetHBox The HBox node to attach the tooltip to.
     * @param resources  A list of ResourceDetail objects, where each contains the label text and
     *                   the Image object.
     */
    private void setupStructuredTooltip(HBox targetHBox, List<ResourceDetail> resources) {
        // Create the VBox to hold the resource HBoxes (vertical stacking)
        HBox tooltipContent = new HBox(5); // 5 pixels spacing between resource rows
        tooltipContent.setPadding(new Insets(10)); // Add some padding around the content

        // Add each resource line to the tooltip content VBox
        for (ResourceDetail resource : resources) {
            tooltipContent.getChildren()
                .add(createResourceHBox(resource.getLabelText(), resource.getImage()));
        }

        // Create the Tooltip
        Tooltip tooltip = new Tooltip();
        tooltip.setGraphic(tooltipContent); // Set the VBox as the graphic content
        tooltip.setShowDelay(Duration.millis(10)); // Show quickly
        tooltip.getStyleClass().add("tooltip-resources");

        // Install the Tooltip on the target HBox
        Tooltip.install(targetHBox, tooltip);
    }

    /**
     * Helper method to create an HBox containing an ImageView and a Label, mimicking the structure
     * seen in your provided image (horizontal alignment).
     *
     * @param labelText The text for the label (e.g., "1", "2", "3").
     * @param image     The Image object to display.
     * @return An HBox containing the ImageView and Label.
     */
    private HBox createResourceHBox(String labelText, Image image) {
        HBox resourceBox = new HBox(5); // 5 pixels spacing between image and label
        resourceBox.setAlignment(Pos.CENTER_LEFT); // Align content to the center-left

        ImageView imageView = new ImageView(image); // Use the provided Image directly
        imageView.setFitWidth(32); // Set desired image width
        imageView.setPreserveRatio(true); // Maintain aspect ratio

        Label label = new Label(labelText);

        resourceBox.getChildren().addAll(imageView, label);
        return resourceBox;
    }

    // ___ InGame Chat ___

    public void handleNewMessages() {
        // only switch to chat preview if chat isn't open
        if (!chatPopup.isShowing()) {
            Bounds bounds = chatButton.localToScreen(chatButton.getBoundsInLocal());
            double x =
                bounds.getMinX() + 2; // add two pixels so macos can render the popup correctly
            double y = bounds.getMaxY(); // directly below button
            // set popup to stay when opened by external message
            chatPopup.setAutoHide(false);
            // disable chat bar
            chatComponent.setRenderWithoutChatBar(true);
            chatPopup.show(app.stage(), x, y);
            // start timer for vanishing popup after 10 seconds
            chatTimer.play();
        }
    }

    @OnRender(4)
    public void render_inGame_chat() {
        // Add a chat component to chatPopup
        chatComponent = app.initAndRender(chatComponentProvider.get(),
            Map.of("gameID", this.activeGameCache.getGameId(), "notifyForNewMessages",
                (Runnable) this::handleNewMessages));
        chatPopup.getContent().add(chatComponent);

        // change style of chat bubbles
        chatComponent.setTransparentBackground();

        // configure chat timer to close popup
        chatTimer.setOnFinished(e -> chatPopup.hide());

        // set popup size to 40% screen width and height
        chatComponent.setPrefWidth(app.stage().getWidth() * 0.4);
        chatComponent.setPrefHeight(app.stage().getHeight() * 0.4);

        // update automatically
        app.stage().widthProperty().addListener(
            (obs, oldVal, newVal) -> chatComponent.setPrefWidth(newVal.doubleValue() * 0.4));
        app.stage().heightProperty().addListener((obs, oldVal, newVal) -> {
            chatComponent.setPrefHeight(newVal.doubleValue() * 0.4);
        });

        // add button event for displaying chat
        chatButton.setOnAction(event -> {
            Bounds bounds = chatButton.localToScreen(chatButton.getBoundsInLocal());
            double x =
                bounds.getMinX() + 2; // add two pixels so macos can render the popup correctly
            double y = bounds.getMaxY(); // directly below button
            // set popup to auto disapeare when opened by button
            chatPopup.setAutoHide(true);
            // enable chat bar
            chatComponent.setRenderWithoutChatBar(false);
            // stop automatically vanishing the chat preview
            chatTimer.stop();
            chatPopup.show(app.stage(), x, y);
        });

        // always display chat bar if chat is clicked
        chatComponent.setOnMouseClicked(event -> {
                // set popup to auto disapeare when opened by button
                chatPopup.setAutoHide(true);
                // enable chat bar
                chatComponent.setRenderWithoutChatBar(false);
                // stop automatically vanishing the chat preview
                chatTimer.stop();
            }
        );
    }

    // ___ Destroy Logic ___

    /**
     * Called when the component is destroyed. Disposes of any subscriptions.
     */
    @OnDestroy
    public void destroy() {
        subscriber.dispose();
    }
}
