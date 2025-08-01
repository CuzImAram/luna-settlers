package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.ControllerUtil;
import de.uniks.stp25.settletp.util.Dialog;
import de.uniks.stp25.settletp.util.ErrorHandler;
import de.uniks.stp25.settletp.util.PersistenceManager;
import io.reactivex.rxjava3.core.Scheduler;
import io.reactivex.rxjava3.disposables.Disposable;
import java.util.Objects;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.geometry.Bounds;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import org.fulib.fx.FulibFxApp;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.controller.Subscriber;

@Component(view = "SettingsComponent.fxml")
@Singleton
public class SettingsComponent extends HBox {

    public static final AppLogger log = AppLogger.of(SettingsComponent.class);

    @FXML
    private Slider volumeMusicSlider;
    @FXML
    private Slider volumeVFXSlider;
    @FXML
    private CheckBox silentMusicCheckBox;
    @FXML
    private CheckBox silentVFXCheckBox;
    @FXML
    private CheckBox fullscreenCheckBox;
    @FXML
    private Button deleteButton;
    @FXML
    private Region deleteSpacer;
    @FXML
    private VBox backgroundBox;
    @FXML
    private HBox backdrop;
    @FXML
    private Button backButton;
    @FXML
    private Label vfxPercentageLabel;
    @FXML
    private Label musicPercentageLabel;

    @Inject
    public SoundService soundService;
    @Inject
    public App app;
    @Inject
    Scheduler fx;
    @Inject
    public UserService userService;
    @Inject
    public TokenProvider tokenProvider;
    @Inject
    public PersistenceManager persistenceManager;

    final Subscriber subscriber = new Subscriber();
    private static final Popup SETTINGS_POPUP = new Popup();
    private static ChangeListener<Number> stageWidthListener;
    private static ChangeListener<Number> stageHeightListener;

    public void setShowDeleteOption(boolean showDeleteOption) {
        this.showDeleteOption = showDeleteOption;
    }

    private boolean showDeleteOption = false;

    public void setShowBackdrop(boolean showBackdrop) {
        this.showBackdrop = showBackdrop;
    }

    public void setBackButtonAction(Runnable runnable) {
        this.backButton.setOnAction(e -> runnable.run());
    }

    private boolean showBackdrop = true;

    @Inject // for dagger
    public SettingsComponent() {
    }

    public static void initAndDisplaySettingsPopup(FulibFxApp app, Button openSettingsButton,
        Provider<SettingsComponent> settingsComponentProvider, boolean showDeleteOption) {

        SettingsComponent settingsComponent = app.initAndRender(settingsComponentProvider.get());

        settingsComponent.showDeleteOption = showDeleteOption;
        settingsComponent.showBackdrop = false;

        if (SETTINGS_POPUP.getContent().isEmpty()) {
            SETTINGS_POPUP.setAutoHide(true);
            SETTINGS_POPUP.addEventFilter(KeyEvent.KEY_PRESSED, ke -> {
                if (ke.getCode() == KeyCode.ESCAPE) {
                    SETTINGS_POPUP.hide();
                    ke.consume();
                }
            });
        } else {
            SETTINGS_POPUP.getContent().clear();
        }
        SETTINGS_POPUP.getContent().add(settingsComponent);
        SETTINGS_POPUP.setAutoFix(false); // we move popup by ourselves

        Runnable relocate = () -> {
            Bounds b = app.stage().getScene().getRoot()
                .localToScreen(app.stage().getScene()
                    .getRoot()
                    .getBoundsInLocal());
            SettingsComponent.SETTINGS_POPUP.setX(b.getMinX() + 1);
            SettingsComponent.SETTINGS_POPUP.setY(
                b.getMinY() + 1 + (app.stage().isFullScreen() || app.stage().isMaximized() ? 0
                    : 22)); // fix for macOS fullscreen behaviour
        };

        app.stage().widthProperty().addListener((obs, oldV, newV) -> relocate.run());
        app.stage().heightProperty().addListener((obs, oldV, newV) -> relocate.run());
        app.stage().xProperty().addListener((obs, oldV, newV) -> relocate.run());
        app.stage().yProperty().addListener((obs, oldV, newV) -> relocate.run());
        app.stage().iconifiedProperty().addListener((obs, oldV, newV) -> {
            if (newV) {
                SettingsComponent.SETTINGS_POPUP.hide();
            } else {
                SettingsComponent.SETTINGS_POPUP.show(app.stage());
                relocate.run();
            }
        });

        settingsComponent.setPrefWidth(settingsComponent.backgroundBox.getWidth());
        settingsComponent.setPrefHeight(settingsComponent.backgroundBox.getHeight());

        openSettingsButton.setOnAction(ev -> {
            SettingsComponent.SETTINGS_POPUP.show(app.stage());
            relocate.run();
            settingsComponent.update();
        });

        log.info("SC", "Settings popup prepared");

    }

    @OnRender
    public void render() {
        // set if currently muted
        update();
    }

    public void update() {
        log.info("SC", "Settings popup updated");

        silentMusicCheckBox.setSelected(soundService.isMusicMuted());
        volumeMusicSlider.setValue(soundService.getMusicVolume());
        this.musicPercentageLabel.setText(
            String.format("%.0f", soundService.getMusicVolume() * 100));

        silentVFXCheckBox.setSelected(soundService.isVFXMuted());
        volumeVFXSlider.setValue(soundService.getVFXVolume());
        this.vfxPercentageLabel.setText(String.format("%.0f", soundService.getVFXVolume() * 100));

        fullscreenCheckBox.setSelected(
            ControllerUtil.isFullscreenLocked(app.stage(), persistenceManager));

        this.deleteButton.setVisible(this.showDeleteOption);
        this.deleteSpacer.setVisible(this.showDeleteOption);
        if (this.showBackdrop) {
            this.backdrop.getStyleClass().add("backdrop");
            this.backgroundBox.setStyle("-fx-background-color: transparent;");
        } else {
            this.backdrop.getStyleClass().remove("backdrop");
            this.backgroundBox.setStyle("");
        }
    }

    public void destroy() {
        SettingsComponent.SETTINGS_POPUP.hide();
        if (app != null && app.stage() != null && app.stage().widthProperty() != null
            && app.stage().heightProperty() != null) {
            app.stage().widthProperty().removeListener(stageWidthListener);
            app.stage().heightProperty().removeListener(stageHeightListener);
            stageHeightListener = null;
            stageWidthListener = null;
        }
        this.subscriber.dispose();
    }

    @FXML
    private void silentVFXCheckBoxAction() {
        boolean muted = silentVFXCheckBox.isSelected();
        soundService.setVFXMuted(muted);
        log.info("SC", "Mute VFX switched to {}", muted);
    }

    @FXML
    private void silentMusicCheckBoxAction() {
        boolean muted = silentMusicCheckBox.isSelected();
        soundService.setMusicMuted(muted);
        log.info("SC", "Mute music switched to {}", muted);
    }

    @FXML
    private void handleVFXVolumeChanged() {
        double volume = this.volumeVFXSlider.getValue();
        soundService.setVFXVolume(volume);
        this.vfxPercentageLabel.setText(String.format("%.0f", volume * 100));
        log.info("SC", "VFX Volume changed to {}", volume);
    }

    @FXML
    private void handleMusicVolumeChanged() {
        double volume = this.volumeMusicSlider.getValue();
        soundService.setMusicVolume(volume);
        this.musicPercentageLabel.setText(String.format("%.0f", volume * 100));
        log.info("SC", "Music volume changed to {}", volume);
    }

    @FXML
    private void fullscreenCheckBoxAction() {
        boolean fullscreen = fullscreenCheckBox.isSelected();
        ControllerUtil.setLockedFullscreen(fullscreen, app.stage(), persistenceManager);
        log.info("SC", "Fullscreen changed to {}", fullscreenCheckBox.isSelected());
    }

    @FXML
    private void deleteButtonAction() {
        log.info("SC", "Delete button selected");

        Popup confirmPopup = new Popup();
        VBox confirmBox = new VBox(10);
        confirmBox.getStylesheets().add(Objects.requireNonNull(
                Dialog.class.getResource("/de/uniks/stp25/settletp/style/general.css"))
            .toExternalForm());
        confirmBox.getStyleClass().add("confirm-popup");
        Label confirmLabel = new Label("Deleting your account is irreversible.\nContinue?");
        confirmLabel.setAlignment(Pos.CENTER);
        confirmLabel.setMaxWidth(Double.MAX_VALUE);
        VBox.setMargin(confirmLabel, new Insets(0, 0, 15, 0));
        confirmLabel.setStyle("-fx-font-size: 20");
        Button yesButton = new Button("Continue");
        yesButton.getStyleClass().add("auth-button-red");
        yesButton.setStyle("-fx-text-fill: red;");
        Button cancelButton = new Button("Cancel");
        cancelButton.getStyleClass().add("auth-button");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        yesButton.setDefaultButton(true);
        HBox confirmButtons = new HBox(10, yesButton, spacer, cancelButton);
        HBox.setMargin(confirmButtons, new Insets(0, 15, 0, 15));
        confirmBox.getChildren().addAll(confirmLabel, confirmButtons);
        confirmPopup.getContent().add(confirmBox);

        confirmPopup.show(app.stage(), app.stage().getWidth() / 2 - confirmBox.getWidth() / 2,
            app.stage().getHeight() / 2 - confirmBox.getHeight() / 2);

        // Confirm deletion
        yesButton.setOnAction(e -> {
            confirmPopup.hide();
            deleteAccount();
        });

        // Cancel deletion
        cancelButton.setOnAction(e -> confirmPopup.hide());
    }

    private void deleteAccount() {
        String myUserId = tokenProvider.getCurrentUser()._id();

        Disposable d = userService.deleteUser(myUserId).observeOn(fx).subscribe(deleted -> {
            log.info("SC", "Account deleted {}", myUserId);
            app.show("/login/login");
            this.destroy();
        }, error -> ErrorHandler.create().on(401, e -> Dialog.error(e, "Unauthorized"))
            .on(404, e -> Dialog.error(e, "User not found")).handle(error));
        subscriber.subscribe(d);
    }

    @FXML
    private void backButtonAction() {
        log.info("SC", "Back button selected");
        SettingsComponent.SETTINGS_POPUP.hide();
    }
}
