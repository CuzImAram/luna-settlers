package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.*;

import de.uniks.stp25.settletp.model.enums.SoundEnum;
import de.uniks.stp25.settletp.util.PersistenceManager;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests the state-handling logic of {@link SoundService}. Actual audio output
 * is not required because the tests run in a head-less environment where
 * {@code GraphicsEnvironment.isHeadless()==true}. This triggers the early
 * return paths inside <code>playSoundEffect</code> and <code>playMusic</code>
 * which keeps the tests lightweight and OS-independent.
 */
public class SoundServiceTest {

    private static final Path SETTINGS = Path.of("data/Settings.json");
    private Path backup;

    private PersistenceManager pm;

    @BeforeEach
    void prepare() throws IOException {
        // Backup settings if present to not leak test state
        if (Files.exists(SETTINGS)) {
            backup = Files.createTempFile("Settings", ".json.bak");
            Files.copy(SETTINGS, backup, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        Files.deleteIfExists(SETTINGS);

        pm = new PersistenceManager();
    }

    @AfterEach
    void cleanup() throws IOException {
        Files.deleteIfExists(SETTINGS);
        if (backup != null) {
            Files.copy(backup, SETTINGS, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Files.deleteIfExists(backup);
        }
    }

    @Test
    @DisplayName("Volumes and mute flags persist and validate input range")
    void testVolumeAndMuteHandling() {
        SoundService s = new SoundService(pm);

        // Defaults (loaded from brand new PM)
        assertEquals(0.6, s.getMusicVolume(), 1e-6);
        assertEquals(0.6, s.getVFXVolume(), 1e-6);
        assertFalse(s.isMusicMuted());
        assertFalse(s.isVFXMuted());

        // Invalid volume is ignored
        s.setVFXVolume(1.1);
        assertEquals(0.6, s.getVFXVolume(), 1e-6);

        // Valid volume is accepted and persisted
        s.setVFXVolume(0.8);
        assertEquals(0.8, s.getVFXVolume(), 1e-6);

        // Toggle muting flags – persistence + side effects (no exception) expected
        s.setMusicMuted(true);
        assertTrue(s.isMusicMuted());
        s.setMusicMuted(false); // head-less -> playMusic early outs
        assertFalse(s.isMusicMuted());

        s.setVFXMuted(true);
        assertTrue(s.isVFXMuted());

        // Spin up a *new* SoundService instance to verify persistence across sessions
        SoundService reloaded = new SoundService(new PersistenceManager());
        assertEquals(0.8, reloaded.getVFXVolume(), 1e-6);
        assertTrue(reloaded.isVFXMuted());
    }

    @Test
    void testPlayMethodsDoNotThrowInHeadlessMode() {
        SoundService s = new SoundService(pm);

        s.playSoundEffect(SoundEnum.BUTTON_CLICK_SOUND);
        s.playMusic();
        s.stopMusic();

        // Reaching this line without exception is success
        assertTrue(true);
    }
}

