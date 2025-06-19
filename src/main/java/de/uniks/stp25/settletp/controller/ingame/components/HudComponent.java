package de.uniks.stp25.settletp.controller.ingame.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.controller.ingame.InGameController;
import de.uniks.stp25.settletp.controller.menu.components.BurgerMenuComponent;
import de.uniks.stp25.settletp.model.Building;
import de.uniks.stp25.settletp.model.Player;
import de.uniks.stp25.settletp.model.ResourceDetail;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.cache.ActiveGameCache;
import de.uniks.stp25.settletp.model.enums.BuildingEnum;
import de.uniks.stp25.settletp.model.enums.Resources;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.network.websocket.WebSocketBus;
import de.uniks.stp25.settletp.services.ActiveGameService;
import de.uniks.stp25.settletp.services.annotation.OnEvent;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.AvatarCache;
import de.uniks.stp25.settletp.util.AvatarUtil;
import de.uniks.stp25.settletp.util.ControllerUtil;
import io.reactivex.rxjava3.core.Scheduler;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.collections.MapChangeListener;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Point2D;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.input.MouseEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Popup;
import javafx.util.Duration;
import javax.inject.Inject;
import javax.inject.Provider;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnInit;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;
import org.fulib.fx.controller.Subscriber;

@Component(view = "HudComponent.fxml")
public class HudComponent extends HBox {

    public static final AppLogger log = AppLogger.of(HudComponent.class);
    // inGame chat fields
    private ChatComponent chatComponent;
    private final Popup chatPopup = new Popup();
    private final PauseTransition chatTimer = new PauseTransition(Duration.seconds(10));

    // Image fields for structure hover effects
    private final Image hyperlaneImageNormal = new Image(Objects.requireNonNull(
        getClass().getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/hud/structure-hyperlane.png")));
    private final Image hyperlaneImageBright = new Image(Objects.requireNonNull(
        getClass().getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/hud/structure-hyperlane-bright.png")));
    private final Image outpostImageNormal = new Image(Objects.requireNonNull(
        getClass().getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/hud/structure-outpost.png")));
    private final Image outpostImageBright = new Image(Objects.requireNonNull(
        getClass().getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/hud/structure-outpost-bright.png")));
    private final Image starbaseImageNormal = new Image(Objects.requireNonNull(
        getClass().getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/hud/structure-starbase.png")));
    private final Image starbaseImageBright = new Image(Objects.requireNonNull(
        getClass().getResourceAsStream(
            "/de/uniks/stp25/settletp/assets/hud/structure-starbase-bright.png")));

    // _______ FXML Elements _____________
    @FXML
    public ImageView structureStarbaseImage;
    @FXML
    public ImageView structureOutpostImage;
    @FXML
    public ImageView structureHyperlaneImage;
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
    @FXML
    public HBox structureOutpostHbox;
    @FXML
    public HBox structureHyperlaneHbox;
    @FXML
    public HBox structureStarbaseHbox;

    // Store Tooltip instances for dynamic updates
    private Tooltip outpostTooltip;
    private Tooltip hyperlaneTooltip;
    private Tooltip starbaseTooltip;

    // Store previous resource values for diff tooltip
    private Map<Resources, Integer> previousResources;
    // Store previous building values for diff tooltip
    private Map<BuildingEnum, Integer> previousBuildings;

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
    public ActiveGameService activeGameService;
    @Inject
    public ActiveGameCache activeGameCache;
    @Inject
    public BuildingComponent buildingComponent;

    // _______ Params _____________
    @Param("parentOverlay")
    public StackPane parentStackPane;
    @Param("parent")
    public VBox parentVBox;
    @Param("inGameController")
    public InGameController inGameController;

    private User user;

    // _______ listeners _____________
    private List<MapChangeListener<String, User>> listeners = new ArrayList<>();

    // _______ State Variables _____________
    private boolean isClickable;
    private ImageView selectedStructureImage = null;

    /**
     * Constructor for HudComponent. Injected by Dagger.
     */
    @Inject
    HudComponent() {
    }

    /**
     * Initializes the component. Called once after all fields have been injected. This method
     * initializes the ActiveGameService and adds this component as a dispatcher.
     */
    @OnInit
    public void init() {
        activeGameService.init();
        activeGameService.addDispatcher(this);
        user = tokenProvider.getCurrentUser();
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
     * Renders the burger menu component. Initializes and prepares the burger menu in the HUD.
     */
    @OnRender(1)
    public void renderBurgerMenu() {
        BurgerMenuComponent burgerMenuComponent = burgerMenuComponentProvider.get();
        app.initAndRender(burgerMenuComponent, Map.of(
            "parent", parentStackPane,
            "button", burgerMenuButton
        ));
        burgerMenuComponent.prepare(true);
    }

    /**
     * Renders the sound toggle button and sets its initial state. Also sets up the event handler
     * for toggling sound.
     */
    @OnRender(2)
    public void renderSoundToggle() {
        toggleSoundButton.setSelected(tokenProvider.isMuted());
        toggleSoundButton.setOnAction(this::handleSoundButton);
    }

    /**
     * Handles the action of the sound toggle button. Updates the mute state in the token provider.
     *
     * @param event The action event from the sound toggle button.
     */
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
    @OnRender
    public void renderPlayerResourcesAndStructures() {
        // Listen to ActiveGameCache.currentPlayerProperty for updates to the current player
        activeGameCache.getCurrentPlayerProperty().addListener((obs, oldPlayer, newPlayer) -> {
            // updateResourcesAndStructures is already called within its own Platform.runLater
            // so, direct call here is fine, and it will handle its own Platform.runLater for UI updates.
            updateResourcesAndStructures(newPlayer);
        });

        // Initial display based on the current player from the cache
        Player initialPlayer = activeGameCache.getCurrentPlayerProperty().get();
        updateResourcesAndStructures(
            initialPlayer); // This will now also trigger initial tooltip styling
    }

    /**
     * Updates the display of resources and structures based on player data. Also handles showing
     * change tooltips and updating previous values.
     *
     * @param player The current player whose data is displayed
     */
    private void updateResourcesAndStructures(Player player) {
        Platform.runLater(() -> {
            if (player != null && player.resources() != null
                && player.remainingBuildings() != null) {
                Map<Resources, Integer> newResources = player.resources();
                Map<BuildingEnum, Integer> newBuildings = player.remainingBuildings();

                structureHyperlaneLabel.setText(
                    String.valueOf(newBuildings.getOrDefault(BuildingEnum.ROAD, 0)));
                structureOutpostLabel.setText(
                    String.valueOf(newBuildings.getOrDefault(BuildingEnum.SETTLEMENT, 0)));
                structureStarbaseLabel.setText(
                    String.valueOf(newBuildings.getOrDefault(BuildingEnum.CITY, 0)));

                // Show resource change tooltips
                if (previousResources != null) {
                    if (TimeDiceComponent.getClickedButton()) {
                        TimeDiceComponent.setClickedButton(false);
                        PauseTransition pause = new PauseTransition(
                            Duration.millis(TimeDiceComponent.getDiceAnimationCompleteMilli()));
                        pause.setOnFinished(event -> {
                            toolTipResourceCheckAll(newResources);
                            updateResources(newResources);
                            previousResources = new HashMap<>(newResources);
                        });
                        pause.play();
                    } else {
                        updateResources(newResources);
                        toolTipResourceCheckAll(newResources);
                        previousResources = new HashMap<>(newResources);
                    }
                } else {
                    updateResources(newResources);
                    previousResources = new HashMap<>(newResources);
                }
                // Show structure change tooltips and handle deselection
                if (previousBuildings != null) {
                    checkAndShowChangeTooltip(structureHyperlaneLabel,
                        newBuildings.getOrDefault(BuildingEnum.ROAD, 0),
                        previousBuildings.getOrDefault(BuildingEnum.ROAD, 0));
                    checkAndShowChangeTooltip(structureOutpostLabel,
                        newBuildings.getOrDefault(BuildingEnum.SETTLEMENT, 0),
                        previousBuildings.getOrDefault(BuildingEnum.SETTLEMENT, 0));
                    checkAndShowChangeTooltip(structureStarbaseLabel,
                        newBuildings.getOrDefault(BuildingEnum.CITY, 0),
                        previousBuildings.getOrDefault(BuildingEnum.CITY, 0));

                    // Check if selected structure count decreased and deselect if necessary
                    if (selectedStructureImage != null) {
                        BuildingEnum buildingTypeToCheck = null;
                        Image normalImageToReset = null;

                        if (selectedStructureImage == structureHyperlaneImage) {
                            buildingTypeToCheck = BuildingEnum.ROAD;
                            normalImageToReset = hyperlaneImageNormal;
                        } else if (selectedStructureImage == structureOutpostImage) {
                            buildingTypeToCheck = BuildingEnum.SETTLEMENT;
                            normalImageToReset = outpostImageNormal;
                        } else if (selectedStructureImage == structureStarbaseImage) {
                            buildingTypeToCheck = BuildingEnum.CITY;
                            normalImageToReset = starbaseImageNormal;
                        }

                        if (buildingTypeToCheck != null) {
                            int oldCount = previousBuildings.getOrDefault(buildingTypeToCheck, 0);
                            int newCount = newBuildings.getOrDefault(buildingTypeToCheck, 0);
                            if (newCount < oldCount) {
                                log.debug("HUD",
                                    "Building count for {} decreased from {} to {}. Deselecting.",
                                    buildingTypeToCheck, oldCount, newCount);
                                resetImageViewToNormal(selectedStructureImage, normalImageToReset);
                                selectedStructureImage = null;
                                updatePreview(); // Disable preview
                            }
                        }
                    }
                }

                // After updating main HUD, refresh tooltip styles
                if (outpostTooltip != null) {
                    updateTooltipResourceStyles(outpostTooltip, player);
                }
                if (hyperlaneTooltip != null) {
                    updateTooltipResourceStyles(hyperlaneTooltip, player);
                }
                if (starbaseTooltip != null) {
                    updateTooltipResourceStyles(starbaseTooltip, player);
                }

                // Update previous resources and buildings
                previousBuildings = new HashMap<>(newBuildings);

            }
        });
    }

    private void toolTipResourceCheckAll(Map<Resources, Integer> newResources) {
        checkAndShowChangeTooltip(resourceHeliumLabel,
            newResources.getOrDefault(Resources.ORE, 0),
            previousResources.getOrDefault(Resources.ORE, 0));
        checkAndShowChangeTooltip(resourceBiofiberLabel,
            newResources.getOrDefault(Resources.WOOL, 0),
            previousResources.getOrDefault(Resources.WOOL, 0));
        checkAndShowChangeTooltip(resourceCarbonfiberLabel,
            newResources.getOrDefault(Resources.LUMBER, 0),
            previousResources.getOrDefault(Resources.LUMBER, 0));
        checkAndShowChangeTooltip(resourceAlloysLabel,
            newResources.getOrDefault(Resources.BRICK, 0),
            previousResources.getOrDefault(Resources.BRICK, 0));
        checkAndShowChangeTooltip(resourceFoodLabel,
            newResources.getOrDefault(Resources.GRAIN, 0),
            previousResources.getOrDefault(Resources.GRAIN, 0));
    }

    private void updateResources(Map<Resources, Integer> newResources) {
        resourceHeliumLabel.setText(
            String.valueOf(newResources.getOrDefault(Resources.ORE, 0)));
        resourceBiofiberLabel.setText(
            String.valueOf(newResources.getOrDefault(Resources.WOOL, 0)));
        resourceCarbonfiberLabel.setText(
            String.valueOf(newResources.getOrDefault(Resources.LUMBER, 0)));
        resourceAlloysLabel.setText(
            String.valueOf(newResources.getOrDefault(Resources.BRICK, 0)));
        resourceFoodLabel.setText(
            String.valueOf(newResources.getOrDefault(Resources.GRAIN, 0)));
    }


    /**
     * Checks for a change in value and shows a change tooltip if needed.
     *
     * @param label     The label to show the tooltip for
     * @param newAmount The new value
     * @param oldAmount The previous value
     */
    private void checkAndShowChangeTooltip(Label label, int newAmount, int oldAmount) {
        int change = newAmount - oldAmount;
        if (change != 0) {
            showChangeTooltip(label, change);
        }
    }

    /**
     * Shows a tooltip indicating the change amount.
     *
     * @param targetLabel  The label to show the tooltip for
     * @param changeAmount The amount of change to display
     */
    private void showChangeTooltip(Label targetLabel, int changeAmount) {
        Tooltip changeTooltip = new Tooltip((changeAmount > 0 ? "+" : "") + changeAmount);
        changeTooltip.getStyleClass().add("tooltip-resources");

        // Get the bottom center of the label in screen coordinates
        Point2D labelBottomCenter = targetLabel.localToScreen(
            targetLabel.getLayoutBounds().getMinX() + targetLabel.getWidth() / 2,
            targetLabel.getLayoutBounds().getMaxY()
        );

        // Show the tooltip at the bottom center of the label (initial X is just labelBottomCenter.getX())
        changeTooltip.show(
            targetLabel.getScene().getWindow(),
            labelBottomCenter.getX(),
            labelBottomCenter.getY() + 5
        );

        // After the tooltip is shown, move it so its center (not top left) is at the label's bottom center
        Platform.runLater(() -> {
            double tooltipWidth = changeTooltip.getWidth();
            double textWidth = changeTooltip.getGraphic() == null ? changeTooltip.getWidth()
                : changeTooltip.getGraphic().getBoundsInParent().getWidth();
            // If the tooltip has a graphic, use its width, else fallback to tooltip width
            double centerOffset = textWidth > 0 ? textWidth / 2 : tooltipWidth / 2;
            changeTooltip.setX(labelBottomCenter.getX() - centerOffset);
            ControllerUtil.fadeInTooltip(changeTooltip);
        });

        PauseTransition delay = new PauseTransition(Duration.seconds(2));
        delay.setOnFinished(
            event -> ControllerUtil.fadeOutTooltip(changeTooltip, changeTooltip::hide));
        delay.play();
    }

    // ___ Avatar and Name Display Logic _____

    /**
     * Renders the avatar and name in the HUD. Sets up a listener to update the display when the
     * current user changes.
     */
    @OnRender(1)
    public void renderAvatarAndNameHud() {
        listeners.add(change -> {
            if (user == null || user._id() == null) {
                return;
            }
            if (change.getKey().equals(user._id())) {
                if (change.wasAdded()) {
                    user = change.getValueAdded();
                }
                updateAvatarAndName(user);
            }
        });

        listeners.forEach(it -> this.activeGameCache.getUsers().addListener(it));
        username.setText(user.name() != null ? user.name() : "");
        profileImage.setImage(AvatarUtil.loadAvatar(user.avatar(), 64, 64));
    }

    /**
     * Updates the avatar and username display.
     *
     * @param user The user whose avatar and name to display
     */
    private void updateAvatarAndName(User user) {
        username.setText(user != null && user.name() != null ? user.name() : "Guest");
        profileImage.setImage(user != null ? AvatarCache.get(user.avatar(), 64, 64) : null);

        Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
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

    /**
     * Subscribes to WebSocket events for user updates. Updates the avatar and name when the current
     * user is updated.
     */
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
                        log.info("WebSocket user update received for current user: {}",
                            userEvent.data().name());
                        Platform.runLater(() -> updateAvatarAndName(userEvent.data()));
                    },
                    error -> log.error("Error in HudComponent user update listener",
                        String.valueOf(error))
                )
            );
        }
    }

    // ___ Tooltip Initialization for Structures ___

    /**
     * Initializes the tooltips for structure HBoxes. Sets up the tooltips for outpost, hyperlane,
     * and starbase structures.
     */
    @OnRender(3)
    public void initializeToolTip() {
        // Ensure resource data is available before setting up tooltips
        if (activeGameCache.getOutpostResourcesCache() == null ||
            activeGameCache.getHyperlaneResourcesCache() == null ||
            activeGameCache.getStarbaseResourcesCache() == null ||
            activeGameCache.getImageToResourceTypeMapCache().isEmpty()) {
            log.warn("HUD",
                "Attempting to initialize tooltips in initializePopUp, but resource data in ActiveGameCache appears uninitialized. Deferring or skipping.");
            // Optionally, schedule a retry or listen for an event indicating data readiness
            return;
        }
        log.info("HUD", "Proceeding with tooltip initialization in initializePopUp.");
        setupStructuredTooltip(structureOutpostHbox, activeGameCache.getOutpostResourcesCache());
        setupStructuredTooltip(structureHyperlaneHbox,
            activeGameCache.getHyperlaneResourcesCache());
        setupStructuredTooltip(structureStarbaseHbox, activeGameCache.getStarbaseResourcesCache());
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
        if (resources != null) { // Null check for resources is fine to keep
            for (ResourceDetail resource : resources) {
                tooltipContent.getChildren()
                    .add(createResourceHBox(resource.getLabelText(), resource.getImage()));
            }
        }

        // Create the Tooltip
        Tooltip currentTooltip = new Tooltip();
        currentTooltip.setGraphic(tooltipContent);
        currentTooltip.setShowDelay(Duration.millis(10));
        currentTooltip.getStyleClass().add("tooltip-resources");

        // Store the tooltip instance
        if (targetHBox == structureOutpostHbox) {
            outpostTooltip = currentTooltip;
        } else if (targetHBox == structureHyperlaneHbox) {
            hyperlaneTooltip = currentTooltip;
        } else if (targetHBox == structureStarbaseHbox) {
            starbaseTooltip = currentTooltip;
        }

        // Install the Tooltip on the target HBox
        Tooltip.install(targetHBox, currentTooltip);

        // Fade in when shown
        currentTooltip.setOnShowing(e -> ControllerUtil.fadeInTooltip(currentTooltip));
        // Fade out when hidden
        currentTooltip.setOnHiding(e -> ControllerUtil.fadeOutTooltip(currentTooltip, null));

        updateTooltipResourceStyles(currentTooltip,
            activeGameCache.getCurrentPlayerProperty().get());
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

    /**
     * Helper method to update styles for all labels within a tooltip's graphic. Colors the label
     * based on whether the player has enough resources.
     *
     * @param tooltip       The tooltip whose labels to update
     * @param currentPlayer The current player for resource comparison
     */
    private void updateTooltipResourceStyles(Tooltip tooltip, Player currentPlayer) {
        if (tooltip == null || tooltip.getGraphic() == null) {
            return;
        }
        // Assuming the graphic is the HBox we set in setupStructuredTooltip
        if (!(tooltip.getGraphic() instanceof HBox tooltipContentHBox)) {
            return;
        }

        for (Node node : tooltipContentHBox.getChildren()) {
            // Each child of tooltipContentHBox is a resourceBox (HBox)
            if (node instanceof HBox resourceBox) {
                Label label = null;
                Image image = null;
                String labelText = null;

                // Find the ImageView and Label within the resourceBox
                for (Node item : resourceBox.getChildren()) {
                    if (item instanceof ImageView iv) {
                        image = iv.getImage();
                    } else if (item instanceof Label l) {
                        label = l;
                        labelText = l.getText();
                    }
                }

                if (label != null && image != null && labelText != null) {
                    Resources resourceType = activeGameCache.getImageToResourceTypeMapCache()
                        .get(image);
                    boolean isSufficient = false; // Assume insufficient initially

                    int requiredAmount = 0;
                    try {
                        requiredAmount = Integer.parseInt(labelText);
                    } catch (NumberFormatException e) {
                        log.warn("HUD",
                            "Tooltip: Could not parse required amount '{}' for resource: {}. Marking as insufficient.",
                            labelText, resourceType, e);
                        // isSufficient remains false
                    }

                    if (resourceType != null && currentPlayer != null
                        && currentPlayer.resources() != null && currentPlayer.resources()
                        .containsKey(resourceType)) {
                        if (requiredAmount <= 0) {
                            isSufficient = true;
                        } else {
                            int currentAmount = currentPlayer.resources().get(resourceType);
                            if (currentAmount >= requiredAmount) {
                                isSufficient = true;
                            }
                        }
                    } else if (requiredAmount <= 0) {
                        isSufficient = true;
                    }

                    if (isSufficient) {
                        label.setStyle("-fx-text-fill: rgba(255, 255, 255, 0.8)");
                    } else {
                        label.setStyle("-fx-text-fill: rgba(202, 16, 16, 1)");
                    }
                }
            }
        }
    }

    // ___ InGame Chat ___

    /**
     * This method can be called externally to trigger the appearance of the inGame chat
     */
    public void handleNewMessages() {
        // only switch to chat preview if chat isn't open
        if (!chatPopup.isShowing()) {
            Bounds bounds = chatButton.localToScreen(chatButton.getBoundsInLocal());
            double x =
                bounds.getMinX() + 2; // add two pixels so macOS can render the popup correctly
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

    /**
     * This method renders and initializes the inGame chat
     */
    @OnRender(4)
    public void renderInGameChat() {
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
        app.stage().heightProperty().addListener(
            (obs, oldVal, newVal) -> chatComponent.setPrefHeight(newVal.doubleValue() * 0.4));

        // add button event for displaying chat
        chatButton.setOnAction(event -> {
            Bounds bounds = chatButton.localToScreen(chatButton.getBoundsInLocal());
            double x =
                bounds.getMinX() + 2; // add two pixels so macOS can render the popup correctly
            double y = bounds.getMaxY(); // directly below button
            // set popup to auto disappear when opened by button
            chatPopup.setAutoHide(true);
            // enable chat bar
            chatComponent.setRenderWithoutChatBar(false);
            // stop automatically vanishing the chat preview
            chatTimer.stop();
            chatPopup.show(app.stage(), x, y);
        });

        // always display chat bar if chat is clicked
        chatComponent.setOnMouseClicked(event -> {
                // set popup to auto disappear when opened by button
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
     * Called when the component is destroyed. Disposes of any subscriptions and listeners.
     */
    @OnDestroy
    public void destroy() {
        subscriber.dispose();
        listeners.forEach(it -> this.activeGameCache.getUsers().removeListener(it));
    }

    // ___ Structure Image Hover Effects ___
    // Event handlers for FXML

    /**
     * Handles mouse enter event on the hyperlane image view. Sets the image to its bright version
     * and applies player color tint.
     *
     * @param event The mouse event.
     */
    @FXML
    public void handleHyperlaneMouseEnter(MouseEvent event) {
        log.debug("HUD", "Mouse ENTERED Hyperlane ImageView");
        if (isClickable && structureHyperlaneImage != null
            && structureHyperlaneImage != selectedStructureImage) {
            setImage(structureHyperlaneImage, hyperlaneImageBright);
        } else {
            log.debug("HUD",
                "Hyperlane ImageView not hovered or already selected. isClickable: {}, selected: {}",
                isClickable, selectedStructureImage == structureHyperlaneImage);
        }
    }

    /**
     * Handles mouse exit event on the hyperlane image view. Sets the image back to its normal
     * version and removes any tint.
     *
     * @param event The mouse event.
     */
    @FXML
    public void handleHyperlaneMouseExit(MouseEvent event) {
        log.debug("HUD", "Mouse EXITED Hyperlane ImageView");
        if (structureHyperlaneImage == null) {
            log.warn("HUD", "Hyperlane ImageView is null on mouse exit.");
            return;
        }
        if (!isClickable || structureHyperlaneImage != selectedStructureImage) {
            resetImageViewToNormal(structureHyperlaneImage, hyperlaneImageNormal);
        } else {
            log.debug("HUD",
                "Hyperlane ImageView is selected and clickable, not reverting on mouse exit.");
        }
    }

    /**
     * Handles mouse enter event on the outpost image view. Sets the image to its bright version and
     * applies player color tint.
     *
     * @param event The mouse event.
     */
    @FXML
    public void handleOutpostMouseEnter(MouseEvent event) {
        log.debug("HUD", "Mouse ENTERED Outpost ImageView");
        if (isClickable && structureOutpostImage != null
            && structureOutpostImage != selectedStructureImage) {
            setImage(structureOutpostImage, outpostImageBright);
        } else {
            log.debug("HUD",
                "Outpost ImageView not hovered or already selected. isClickable: {}, selected: {}",
                isClickable, selectedStructureImage == structureOutpostImage);
        }
    }

    /**
     * Handles mouse exit event on the outpost image view. Sets the image back to its normal version
     * and removes any tint.
     *
     * @param event The mouse event.
     */
    @FXML
    public void handleOutpostMouseExit(MouseEvent event) {
        log.debug("HUD", "Mouse EXITED Outpost ImageView");
        if (structureOutpostImage == null) {
            log.warn("HUD", "Outpost ImageView is null on mouse exit.");
            return;
        }
        if (!isClickable || structureOutpostImage != selectedStructureImage) {
            resetImageViewToNormal(structureOutpostImage, outpostImageNormal);
        } else {
            log.debug("HUD",
                "Outpost ImageView is selected and clickable, not reverting on mouse exit.");
        }
    }

    /**
     * Handles mouse enter event on the starbase image view. Sets the image to its bright version
     * and applies player color tint.
     *
     * @param event The mouse event.
     */
    @FXML
    public void handleStarbaseMouseEnter(MouseEvent event) {
        log.debug("HUD", "Mouse ENTERED Starbase ImageView");
        if (isClickable && structureStarbaseImage != null
            && structureStarbaseImage != selectedStructureImage) {
            setImage(structureStarbaseImage, starbaseImageBright);
        } else {
            log.debug("HUD",
                "Starbase ImageView not hovered or already selected. isClickable: {}, selected: {}",
                isClickable, selectedStructureImage == structureStarbaseImage);
        }
    }

    /**
     * Sets the image of an ImageView. If a player color is available, a tinted version of the input
     * image is created using BuildingComponent.tintImage and set. Otherwise, the original input
     * image is set.
     *
     * @param imageView The ImageView to modify.
     * @param baseImage The Image to set on the ImageView (e.g., the bright version for
     *                  hover/selection).
     */
    private void setImage(ImageView imageView, Image baseImage) {
        Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
        if (currentPlayer != null && currentPlayer.color() != null && !currentPlayer.color()
            .isEmpty()
            && currentPlayer.color().matches("^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{8})$")) {

            String hexColor = currentPlayer.color();
            Color tintColor = Color.web(hexColor); // Convert hex string to Color object

            // Assuming BuildingComponent.tintImage now takes a Color object and returns a new, tinted Image
            Image tintedImage = ControllerUtil.tintImage(baseImage, tintColor);

            if (tintedImage != null) {
                imageView.setImage(tintedImage);
            } else {
                // Fallback if tintImage returns null (e.g., error in tinting)
                imageView.setImage(baseImage);
                log.warn("HUD",
                    "BuildingComponent.tintImage returned null. Using base image for {}.",
                    imageView.getId());
            }
            imageView.setEffect(
                null); // Clear any prior JavaFX effects, as the image itself is (or should be) tinted.
        } else {
            // No valid player color, set the original base image
            imageView.setImage(baseImage);
            imageView.setEffect(null); // Clear any prior JavaFX effects.
        }
    }

    /**
     * Handles mouse exit event on the starbase image view. Sets the image back to its normal
     * version and removes any tint.
     *
     * @param event The mouse event.
     */
    @FXML
    public void handleStarbaseMouseExit(MouseEvent event) {
        log.debug("HUD", "Mouse EXITED Starbase ImageView");
        if (structureStarbaseImage == null) {
            log.warn("HUD", "Starbase ImageView is null on mouse exit.");
            return;
        }
        if (!isClickable || structureStarbaseImage != selectedStructureImage) {
            resetImageViewToNormal(structureStarbaseImage, starbaseImageNormal);
        } else {
            log.debug("HUD",
                "Starbase ImageView is selected and clickable, not reverting on mouse exit.");
        }
    }

    /**
     * Resets a given ImageView to its normal image and removes any effects.
     *
     * @param imageView   The ImageView to reset.
     * @param normalImage The normal state image for this ImageView.
     */
    private void resetImageViewToNormal(ImageView imageView, Image normalImage) {
        if (imageView != null) {
            imageView.setImage(normalImage);
            imageView.setEffect(null);
        }
    }

    /**
     * Resets all structure ImageViews to their normal state.
     */
    private void resetAllStructureImagesToNormal() {
        resetImageViewToNormal(structureHyperlaneImage, hyperlaneImageNormal);
        resetImageViewToNormal(structureOutpostImage, outpostImageNormal);
        resetImageViewToNormal(structureStarbaseImage, starbaseImageNormal);
    }

    // Click handlers for structure images
    @FXML
    public void handleHyperlaneClick(MouseEvent event) {
        handleStructureClick(structureHyperlaneImage, hyperlaneImageNormal, hyperlaneImageBright);
    }

    @FXML
    public void handleOutpostClick(MouseEvent event) {
        handleStructureClick(structureOutpostImage, outpostImageNormal, outpostImageBright);
    }

    @FXML
    public void handleStarbaseClick(MouseEvent event) {
        handleStructureClick(structureStarbaseImage, starbaseImageNormal, starbaseImageBright);
    }

    /**
     * Generic click handler for structure ImageViews.
     *
     * @param clickedImage The ImageView that was clicked.
     * @param normalImage  The normal state image for this ImageView.
     * @param brightImage  The bright state image for this ImageView.
     */
    private void handleStructureClick(ImageView clickedImage, Image normalImage,
        Image brightImage) {
        log.debug("HUD", "Structure clicked: {}, isClickable: {}", clickedImage, isClickable);
        if (!isClickable || clickedImage == null) {
            log.debug("HUD", "Click ignored. isClickable: {}, clickedImage: {}", isClickable,
                clickedImage);
            return;
        }

        if (clickedImage == selectedStructureImage) {
            // Clicked on the already selected image: deselect it
            resetImageViewToNormal(clickedImage, normalImage);
            selectedStructureImage = null;
            log.debug("HUD", "Deselected: {}", clickedImage);
        } else {
            // Clicked on a new image: deselect old (if any) and select new
            if (selectedStructureImage != null) {
                // Determine the correct normal image for the previously selected one
                Image oldNormalImage = null;
                if (selectedStructureImage == structureHyperlaneImage) {
                    oldNormalImage = hyperlaneImageNormal;
                } else if (selectedStructureImage == structureOutpostImage) {
                    oldNormalImage = outpostImageNormal;
                } else if (selectedStructureImage == structureStarbaseImage) {
                    oldNormalImage = starbaseImageNormal;
                }
                resetImageViewToNormal(selectedStructureImage, oldNormalImage);
                log.debug("HUD", "Deselected old: {}", selectedStructureImage);
            }
            setImage(clickedImage, brightImage); // Apply bright image and tint
            selectedStructureImage = clickedImage;
            log.debug("HUD", "Selected new: {}", clickedImage);
        }
        updatePreview(); // Add this call
    }

    /**
     * Updates the building preview based on the currently selected structure.
     */
    private void updatePreview() {

        if (selectedStructureImage == null) {
            // No structure selected, so no preview to enable.
            // The disablePreview() call above ensures no preview is shown.
            log.debug("HUD", "No structure selected, preview disabled.");
            return;
        }

        Player currentPlayer = activeGameCache.getCurrentPlayerProperty().get();
        Color tintColor =
            (currentPlayer != null && currentPlayer.color() != null && !currentPlayer.color()
                .isEmpty())
                ? Color.web(currentPlayer.color())
                : Color.DARKGRAY;

        if (selectedStructureImage == structureHyperlaneImage) {
            log.debug("HUD", "Enabling Hyperlane preview.");

            //------------------------------------------------------------------
            // Build the set of all canonical vertex keys that represent the
            // player’s current network and, from that, the set of all roads
            // incident to at least one of these vertices.
            //------------------------------------------------------------------

            java.util.Set<String> networkVertices = new java.util.HashSet<>();

            String myUserId = tokenProvider != null && tokenProvider.getCurrentUser() != null
                ? tokenProvider.getCurrentUser()._id()
                : null;

            for (Building b : activeGameCache.getBuildings()) {
                if (b == null || myUserId == null || !myUserId.equals(b.owner())) {
                    continue; // ignore buildings of other players
                }

                switch (b.type()) {
                    case SETTLEMENT, CITY -> {
                        // Own settlement/city – add its canonical vertex
                        networkVertices.add(canonicalVertexKey(b.x(), b.y(), b.z(), b.side()));
                    }
                    case ROAD -> {
                        // Own road – add its two endpoints
                        networkVertices.addAll(getRoadEndpointKeys(b.x(), b.z(), b.side()));
                    }
                }
            }

            // Compute the set of all roads adjacent to any of the collected vertices
            java.util.Set<String> allowedRoadKeys = new java.util.HashSet<>();

            for (String vKey : networkVertices) {
                String[] split = vKey.split("\\|");
                if (split.length != 2) {
                    continue;
                }
                String[] coords = split[0].split(",");
                if (coords.length != 3) {
                    continue;
                }
                try {
                    int vx = Integer.parseInt(coords[0]);
                    int vz = Integer.parseInt(coords[2]);
                    int vSide = Integer.parseInt(split[1]);

                    for (de.uniks.stp25.settletp.util.HexGridUtil.RoadKey rk :
                        de.uniks.stp25.settletp.util.HexGridUtil
                            .enumerateRoadsAtVertex(vx, vz, vSide)) {

                        String rkCanonical = ActiveGameCache.canonicalRoadKey(
                            new Building(rk.x(), rk.y(), rk.z(), null, rk.side(),
                                BuildingEnum.ROAD, null, null));
                        allowedRoadKeys.add(rkCanonical);
                    }
                } catch (NumberFormatException ignored) {
                    // Malformed key – skip
                }
            }

            // Predicate checks membership in the pre-computed allowed set
            Predicate<int[]> roadPredicate = coords -> {
                int cx = coords[0];
                int cz = coords[2];
                int cside = coords[3];
                int cy = -cx - cz;

                String candidateKey = ActiveGameCache.canonicalRoadKey(
                    new Building(cx, cy, cz, null, cside, BuildingEnum.ROAD, null, null));
                return allowedRoadKeys.contains(candidateKey);
            };

            inGameController.activateRoadPreview(roadPredicate, "build");
        } else if (selectedStructureImage == structureOutpostImage) {
            log.debug("HUD", "Enabling Outpost preview.");
            inGameController.activateSettlementPreview(null, "build");
        } else if (selectedStructureImage == structureStarbaseImage) {
            log.debug("HUD", "Enabling Starbase preview.");
            inGameController.activateCityPreview();
        }

        // Ensure that a previously active city preview is disabled when the
        // starbase icon is no longer selected.
        if (selectedStructureImage != structureStarbaseImage) {
            inGameController.deactivateCityPreview();
        }
    }

    /**
     * Returns {@code true} if the candidate road described by the REST coordinate tuple
     * (x,y,z,side) shares at least one vertex with an already placed road <em>or</em> with a
     * settlement / city that belong to the *current* player.  A road is therefore only placeable
     * if it connects to the player's own road/settlement network.
     *
     * Algorithm:
     * 1.  Collect every *vertex* that is part of the player’s current network:
     *     • the corner on which each of the player’s settlements / cities is built.
     *     • both end vertices of every road owned by the player.
     * 2.  Convert the candidate road into its two canonical end-vertices.
     * 3.  The placement is allowed if at least one of the candidate vertices occurs in the set
     *    determined in step&nbsp;1.
     *
     * This fulfils the requirement that – starting at the player’s own settlements – all directly
     * adjacent roads become buildable and that every newly built road, through its two end nodes,
     * expands the allowed build network.
     */
    private boolean isRoadAdjacentToExisting(int x, int y, int z, int side) {
        // Build set with canonical keys of the candidate road's endpoints
        java.util.Set<String> candidateEndpoints = getRoadEndpointKeys(x, z, side);

        // Determine current user's id – only his/her own buildings are relevant
        String myUserId = null;
        if (tokenProvider != null && tokenProvider.getCurrentUser() != null) {
            myUserId = tokenProvider.getCurrentUser()._id();
        }

        if (myUserId == null) {
            // Fallback: if we cannot determine the current player, retain the old behaviour to
            // avoid blocking road placement completely.
            for (Building b : activeGameCache.getBuildings()) {
                if (b == null) {
                    continue;
                }

                if (b.type() == BuildingEnum.ROAD) {
                    java.util.Set<String> otherEndpoints =
                        getRoadEndpointKeys(b.x(), b.z(), b.side());
                    for (String e : otherEndpoints) {
                        if (candidateEndpoints.contains(e)) {
                            return true;
                        }
                    }
                } else { // settlement / city
                    String vertexKey = canonicalVertexKey(b.x(), b.y(), b.z(), b.side());
                    if (candidateEndpoints.contains(vertexKey)) {
                        return true;
                    }
                }
            }
            return false;
        }

        //------------------------------------------------------------------
        // Build the vertex set of the current player’s network
        //------------------------------------------------------------------
        java.util.Set<String> playerVertexSet = new java.util.HashSet<>();

        for (Building b : activeGameCache.getBuildings()) {
            if (b == null || !myUserId.equals(b.owner())) {
                continue; // skip buildings from other players
            }

            if (b.type() == BuildingEnum.ROAD) {
                playerVertexSet.addAll(getRoadEndpointKeys(b.x(), b.z(), b.side()));
            } else if (b.type() == BuildingEnum.SETTLEMENT || b.type() == BuildingEnum.CITY) {
                playerVertexSet.add(canonicalVertexKey(b.x(), b.y(), b.z(), b.side()));
            }
        }

        // A placement is valid if at least one endpoint is part of the player's network
        for (String endpoint : candidateEndpoints) {
            if (playerVertexSet.contains(endpoint)) {
                return true;
            }
        }

        return false;
    }

    /**
     * Returns the canonical vertex keys (x,y,z|side) for the two endpoints of the road identified
     * by (x,z,side). Only sides 3, 7 or 11 are valid. Cube y is reconstructed from x and z.
     */
    private java.util.Set<String> getRoadEndpointKeys(int x, int z, int side) {
        java.util.Set<String> set = new java.util.HashSet<>(2);

        switch (Math.floorMod(side, 12)) {
            case 3 -> {
                // Between corners 10 and 2 (both canonical side 6)
                int v1x = x;
                int v1z = z - 1;
                int v1y = -v1x - v1z;
                int v2x = x + 1;
                int v2z = z - 1;
                int v2y = -v2x - v2z;
                set.add(v1x + "," + v1y + "," + v1z + "|6");
                set.add(v2x + "," + v2y + "," + v2z + "|6");
            }
            case 7 -> {
                // Between corners 6 (side 6) and 10 (side 6)
                int v1x = x;
                int v1z = z;
                int v1y = -v1x - v1z;
                int v2x = x;
                int v2z = z - 1;
                int v2y = -v2x - v2z;
                set.add(v1x + "," + v1y + "," + v1z + "|6");
                set.add(v2x + "," + v2y + "," + v2z + "|6");
            }
            case 11 -> {
                // Between corners 2 (side 6) and 6 (side 6)
                int v1x = x + 1;
                int v1z = z - 1;
                int v1y = -v1x - v1z;
                int v2x = x;
                int v2z = z;
                int v2y = -v2x - v2z;
                set.add(v1x + "," + v1y + "," + v1z + "|6");
                set.add(v2x + "," + v2y + "," + v2z + "|6");
            }
            default -> {
                // invalid side – leave set empty
            }
        }
        return set;
    }

    /**
     * Converts the given vertex (x,y,z,side) into its canonical representation where side is 0 or 6
     * so that each physical corner appears exactly once. Returns key string x,y,z|side.
     */
    private String canonicalVertexKey(int x, int y, int z, int side) {
        int s = Math.floorMod(side, 12);
        switch (s) {
            case 0, 6 -> {
                return x + "," + y + "," + z + "|" + s;
            }
            case 2 -> {
                int nx = x + 1;
                int nz = z - 1;
                int ny = -nx - nz;
                return nx + "," + ny + "," + nz + "|6";
            }
            case 4 -> {
                int nx = x;
                int nz = z + 1;
                int ny = -nx - nz;
                return nx + "," + ny + "," + nz + "|0";
            }
            case 8 -> {
                int nx = x - 1;
                int nz = z + 1;
                int ny = -nx - nz;
                return nx + "," + ny + "," + nz + "|0";
            }
            case 10 -> {
                int nx = x;
                int nz = z - 1;
                int ny = -nx - nz;
                return nx + "," + ny + "," + nz + "|6";
            }
            default -> {
                return x + "," + y + "," + z + "|" + s; // fallback, should not occur
            }
        }
    }


    /**
     * Handles the "roll" event. Sets the HUD elements to a clickable state and resets any
     * selections or highlights.
     */
    @OnEvent("roll")
    public void handleWhenToClickAllowedRoll() {
        log.info("HUD", "Roll event received.");
        isClickable = true;
        resetAllStructureImagesToNormal(); // Reset visuals
        selectedStructureImage = null;     // Clear selection
    }

    /**
     * Handles the "not-my-turn" event. Sets the HUD elements to a non-clickable state and resets
     * any selections or highlights.
     */
    @OnEvent("not-my-turn")
    public void handleNotMyTurn() {
        log.info("HUD", "Not my turn event received.");
        isClickable = false;
        resetAllStructureImagesToNormal(); // Reset visuals
        selectedStructureImage = null;     // Clear selection
    }

    @OnEvent("build")
    public void handleBuild() {
        log.info("HUD", "Build event received.");
        updatePreview(); // Call the new updatePreview method
    }
}
