package de.uniks.stp25.settletp.controller.menu.components;

import de.uniks.stp25.settletp.model.GameSetting;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javax.inject.Inject;
import org.fulib.fx.annotation.controller.Component;
import org.fulib.fx.annotation.event.OnDestroy;
import org.fulib.fx.annotation.event.OnRender;
import org.fulib.fx.annotation.param.Param;

@Component(view = "SettingsSlider.fxml")
public class SettingsSliderComponent extends HBox {

    @FXML
    public Label settingNameLabel;
    @FXML
    public Slider settingSlider;
    @FXML
    public Label settingValueLabel;

    @Param("setting")
    GameSetting setting;
    @Param("setValue")
    Consumer<Integer> setValue;
    @Param("isHost")
    Supplier<Boolean> isHost;
    @Param("isLocked")
    Supplier<Boolean> isLocked; // Optional parameter for additional locking conditions

    private final ChangeListener<Number> currentSliderValueListener;

    @Inject
    public SettingsSliderComponent() {
        this.currentSliderValueListener = (obs, oldVal, newVal) -> {
            if (isHost.get() && !isSliderLocked()) {
                setValue.accept(settingSlider.valueProperty().intValue());
            }
        };
    }

    public void setSliderValue(int value) {
        if(!isHost.get()) {
            this.settingSlider.setValue(value);
        }
    }

    /**
     * Checks if the slider should be locked based on additional conditions.
     * @return true if the slider should be locked, false otherwise
     */
    private boolean isSliderLocked() {
        return isLocked != null && isLocked.get();
    }

    /**
     * Updates the disabled state of the slider based on current host status and lock conditions.
     * This should be called when the host changes or lock conditions change.
     */
    public void updateDisabledState() {
        if (this.settingSlider != null) {
            // Disable if not host OR if locked by additional conditions
            boolean shouldDisable = !isHost.get() || isSliderLocked();
            this.settingSlider.setDisable(shouldDisable);
        }
    }

    @OnRender
    public void render() {
        this.settingNameLabel.setText(setting.name);

        this.settingSlider.setDisable(!isHost.get());
        this.settingSlider.setBlockIncrement(1);
        this.settingSlider.setMajorTickUnit(10);       // Distance between major tick marks
        this.settingSlider.setMinorTickCount(9);       // Number of minor ticks between majors
        this.settingSlider.setBlockIncrement(1);       // How much the value increases per arrow key
        this.settingSlider.setSnapToTicks(true);

        this.settingSlider.setMin(setting.min);
        this.settingSlider.setMax(setting.max);
        this.settingSlider.setValue(setting.defaultValue);

        this.settingValueLabel.textProperty().bind(settingSlider.valueProperty().asString("%.0f"));
        this.settingSlider.valueProperty().addListener(currentSliderValueListener);
    }

    @OnDestroy
    public void destroy() {
        this.settingSlider.valueProperty().removeListener(currentSliderValueListener);
        this.settingValueLabel.textProperty().unbind();
    }
}
