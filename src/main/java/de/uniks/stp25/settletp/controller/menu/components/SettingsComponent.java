package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.util.AppLogger;
import de.uniks.stp25.settletp.util.ControllerUtil;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.AnchorPane;
import javax.inject.Inject;
import javax.inject.Singleton;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnRender;

@Component(view = "SettingsComponent.fxml")
@Singleton
public class SettingsComponent extends AnchorPane {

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
    private Label deleteLabel;
    @FXML
    private Button deleteButton;
    @FXML
    private Button backButton;

    @Inject
    public SoundService soundService;
    @Inject
    public App app;

    @Inject // for dagger
    public SettingsComponent() {
    }

//    public Popup getSettingsPopup()

    @OnRender
    public void render() {
        // set if currently muted
        silentMusicCheckBox.setSelected(soundService.isMuted());
        silentVFXCheckBox.setSelected(soundService.isMuted());
        fullscreenCheckBox.setSelected(ControllerUtil.isFullscreenLocked(app.stage()));
    }

    @FXML
    private void silentVFXCheckBoxAction() {
        boolean muted = silentVFXCheckBox.isSelected();
        soundService.setMuted(muted);
        log.info("SC", "Mute VFX switched to {}", muted);
    }

    @FXML
    private void silentMusicCheckBoxAction() {
        boolean muted = silentMusicCheckBox.isSelected();
        soundService.setMuted(muted);
        log.info("SC", "Mute music switched to {}", muted);
    }

    @FXML
    private void handleVFXVolumeChanged() {
        log.info("SC", "VFX Volume changed to {}", volumeVFXSlider.getValue());
    }

    @FXML
    private void handleMusicVolumeChanged() {
        log.info("SC", "Music volume changed to {}", volumeMusicSlider.getValue());
    }

    @FXML
    private void fullscreenCheckBoxAction() {
        boolean fullscreen = fullscreenCheckBox.isSelected();
        if (fullscreen) {
            ControllerUtil.lockFullscreen(app.stage());
        } else {
            ControllerUtil.unlockFullscreen(app.stage());
        }
        log.info("SC", "Fullscreen changed to {}", fullscreenCheckBox.isSelected());
    }

    @FXML
    private void deleteButtonAction() {
        log.info("SC", "Delete button selected");
    }

    @FXML
    private void backButtonAction() {
        log.info("SC", "Back button selected");
    }
}
