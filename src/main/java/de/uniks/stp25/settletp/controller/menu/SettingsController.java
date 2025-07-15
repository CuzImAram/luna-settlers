package de.uniks.stp25.settletp.controller.menu;

import de.uniks.stp25.settletp.controller.SimpleController;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.util.AppLogger;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Controller;
import org.fulib.fx.annotation.controller.Title;
import org.fulib.fx.annotation.event.OnRender;

@Title("Luna Settlers")
@Controller
public class SettingsController extends SimpleController {

    public static final AppLogger log = AppLogger.of(SettingsController.class);

    @FXML
    private Slider volumeSlider;
    @FXML
    private CheckBox silentCheckBox;
    @FXML
    private CheckBox fullscreenCheckBox;
    @FXML
    private Label deleteLabel;
    @FXML
    private Button deleteButton;

    @Inject
    public SoundService soundService;

    @Inject // for dagger
    public SettingsController() {
    }

    @Override
    public void init() {
    }

    @OnRender
    public void render() {
        // set if currently muted
        silentCheckBox.setSelected(soundService.isMuted());
    }

    @FXML
    private void silentCheckBoxAction() {
        boolean muted = silentCheckBox.isSelected();
        soundService.setMuted(muted);
        log.info("SC", "Mute switched to {}", muted);
    }

    @FXML
    private void handleVolumeChanged() {
        log.info("SC", "Volume changed to {}", volumeSlider.getValue());
    }

    @FXML
    private void fullscreenCheckBoxAction() {
        log.info("SC", "Fullscreen changed to {}", fullscreenCheckBox.isSelected());
    }

    @FXML
    private void deleteButtonAction() {
        log.info("SC", "Delete button selected");
    }

    @FXML
    private void backButtonAction() {
        log.info("SC", "Back button selected");
        app.show("login/mainLobby");
    }
}
