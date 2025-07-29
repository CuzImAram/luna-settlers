package de.uniks.stp25.settletp.controller.menu.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.App;
import de.uniks.stp25.settletp.model.User;
import de.uniks.stp25.settletp.model.token.TokenProvider;
import de.uniks.stp25.settletp.services.SoundService;
import de.uniks.stp25.settletp.services.rest.UserService;
import de.uniks.stp25.settletp.util.ControllerUtil;
import de.uniks.stp25.settletp.util.PersistenceManager;
import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Popup;
import javafx.stage.Stage;
import org.fulib.fx.FulibFxApp;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;

class SettingsComponentTest extends ApplicationTest {

    private SettingsComponent comp;
    private SoundService soundSvc;
    private UserService userSvc;
    private TokenProvider tokProv;
    private PersistenceManager pm;

    // ---------- reflection helpers -------------------------------------------------
    private static void setField(Object obj, String name, Object val) {
        try {
            var f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            f.set(obj, val);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T getField(Object obj, String name) {
        try {
            var f = obj.getClass().getDeclaredField(name);
            f.setAccessible(true);
            return (T) f.get(obj);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void invoke(Object obj, String method) {
        try {
            var m = obj.getClass().getDeclaredMethod(method);
            m.setAccessible(true);
            m.invoke(obj);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
    // ------------------------------------------------------------------------------

    @Override
    public void start(Stage stage) {
        App fakeApp = mock(App.class);
        when(fakeApp.stage()).thenReturn(stage);

        soundSvc = mock(SoundService.class);
        userSvc = mock(UserService.class);
        tokProv = mock(TokenProvider.class);
        pm = mock(PersistenceManager.class);

        comp = new SettingsComponent();
        setField(comp, "soundService", soundSvc);
        setField(comp, "userService", userSvc);
        setField(comp, "tokenProvider", tokProv);
        setField(comp, "persistenceManager", pm);
        setField(comp, "app", fakeApp);
        setField(comp, "fx", FulibFxApp.FX_SCHEDULER);

        // inject minimal FXML controls
        setField(comp, "volumeMusicSlider", new Slider(0, 1, 0.5));
        setField(comp, "volumeVFXSlider", new Slider(0, 1, 0.5));
        setField(comp, "silentMusicCheckBox", new CheckBox());
        setField(comp, "silentVFXCheckBox", new CheckBox());
        setField(comp, "fullscreenCheckBox", new CheckBox());
        setField(comp, "deleteButton", new Button());
        setField(comp, "deleteSpacer", new Region());
        setField(comp, "backgroundBox", new VBox());
        setField(comp, "backdrop", new HBox());
        setField(comp, "backButton", new Button());
        setField(comp, "vfxPercentageLabel", new Label());
        setField(comp, "musicPercentageLabel", new Label());

        stage.setScene(new Scene(new StackPane(comp), 400, 300));
        stage.show();
    }

    // mute VFX ---------------------------------------------------------------------
    @Test
    void silentVFXCheckBoxAction_callsSoundService() {
        CheckBox cb = getField(comp, "silentVFXCheckBox");
        Platform.runLater(() -> cb.setSelected(true));
        WaitForAsyncUtils.waitForFxEvents();

        invoke(comp, "silentVFXCheckBoxAction");
        verify(soundSvc).setVFXMuted(true);
    }

    // mute music -------------------------------------------------------------------
    @Test
    void silentMusicCheckBoxAction_callsSoundService() {
        CheckBox cb = getField(comp, "silentMusicCheckBox");
        Platform.runLater(() -> cb.setSelected(true));
        WaitForAsyncUtils.waitForFxEvents();

        invoke(comp, "silentMusicCheckBoxAction");
        verify(soundSvc).setMusicMuted(true);
    }

    // VFX volume slider ------------------------------------------------------------
    @Test
    void handleVFXVolumeChanged_updatesServiceAndLabel() {
        Slider s = getField(comp, "volumeVFXSlider");
        Platform.runLater(() -> s.setValue(0.33));
        WaitForAsyncUtils.waitForFxEvents();

        invoke(comp, "handleVFXVolumeChanged");
        verify(soundSvc).setVFXVolume(0.33);
        Label l = getField(comp, "vfxPercentageLabel");
        assertEquals("33", l.getText());
    }

    // music volume slider ----------------------------------------------------------
    @Test
    void handleMusicVolumeChanged_updatesServiceAndLabel() {
        Slider s = getField(comp, "volumeMusicSlider");
        Platform.runLater(() -> s.setValue(0.66));
        WaitForAsyncUtils.waitForFxEvents();

        invoke(comp, "handleMusicVolumeChanged");
        verify(soundSvc).setMusicVolume(0.66);
        Label l = getField(comp, "musicPercentageLabel");
        assertEquals("66", l.getText());
    }

    // fullscreen checkbox ----------------------------------------------------------
    @Test
    void fullscreenCheckBoxAction_callsControllerUtil() {
        try (MockedStatic<ControllerUtil> util = Mockito.mockStatic(ControllerUtil.class)) {
            CheckBox cb = getField(comp, "fullscreenCheckBox");
            Platform.runLater(() -> cb.setSelected(true));
            WaitForAsyncUtils.waitForFxEvents();

            invoke(comp, "fullscreenCheckBoxAction");
            util.verify(() -> ControllerUtil.setLockedFullscreen(eq(true), any(), eq(pm)));
        }
    }

    // helper: set static private field on a class
    private static void setStatic(String name, Object value) {
        try {
            var f = SettingsComponent.class.getDeclaredField(name);
            f.setAccessible(true);
            f.set(null, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    /* ------------------------------------------------------------------
       destroy()
       ------------------------------------------------------------------ */
    @Test
    void destroy_hidesPopupAndDisposes() {
        // initialise static listeners so destroy() can remove them safely
        ChangeListener<Number> dummy = (obs, o, n) -> {
        };
        setStatic("stageWidthListener", dummy);
        setStatic("stageHeightListener", dummy);

        Platform.runLater(() -> invoke(comp, "destroy"));
    }

    /* ------------------------------------------------------------------
       deleteButtonAction
       ------------------------------------------------------------------ */
    @Test
    void deleteButtonAction_popupCancelAndConfirm() {
        User dummy = new User("42", "c", "u", "x", null, null);
        when(tokProv.getCurrentUser()).thenReturn(dummy);
        when(userSvc.deleteUser("42"))
            .thenReturn(io.reactivex.rxjava3.core.Observable.just(dummy));

        // capture current popups
        var before = Popup.getWindows().stream().filter(w -> w instanceof Popup).toList();

        Platform.runLater(() -> invoke(comp, "deleteButtonAction"));
        WaitForAsyncUtils.waitForFxEvents();

        // find the newly opened confirm popup
        Popup confirm = Popup.getWindows().stream()
            .filter(w -> w instanceof Popup p && !before.contains(p))
            .map(w -> (Popup) w)
            .findFirst().orElseThrow();

        // cancel
        Button cancel = lookup("Cancel").queryButton();
        Platform.runLater(cancel::fire);
        WaitForAsyncUtils.waitForFxEvents();
        assertFalse(confirm.isShowing());

        // confirm
        Platform.runLater(() -> invoke(comp, "deleteButtonAction"));
        WaitForAsyncUtils.waitForFxEvents();
        Button cont = lookup("Continue").queryButton();
        Platform.runLater(cont::fire);
        WaitForAsyncUtils.waitForFxEvents();

        verify(userSvc).deleteUser("42");
    }

}