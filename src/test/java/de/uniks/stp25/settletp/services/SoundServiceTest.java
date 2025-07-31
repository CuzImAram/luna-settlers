package de.uniks.stp25.settletp.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEFAULTS;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import de.uniks.stp25.settletp.model.enums.SoundEnum;
import de.uniks.stp25.settletp.util.PersistenceManager;
import java.lang.reflect.Field;
import javafx.scene.media.MediaPlayer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class SoundServiceTest {

    private PersistenceManager pm;
    private SoundService service;

    @BeforeEach
    void setUp() {
        pm = mock(PersistenceManager.class, RETURNS_DEFAULTS);
        when(pm.get(anyString(), eq(Double.class))).thenReturn(null);
        when(pm.get(anyString(), eq(Boolean.class))).thenReturn(null);
        service = new SoundService(pm);
    }

    @AfterEach
    void tearDown() throws Exception {
        setStatic("mutedVFX", false);
        setStatic("mutedMusic", false);
    }

    @Test
    void defaultState() {
        assertFalse(service.isVFXMuted());
        assertFalse(service.isMusicMuted());
        assertEquals(0.6, service.getVFXVolume(), 1e-6);
        assertEquals(0.6, service.getMusicVolume(), 1e-6);
    }

    @Test
    void setVfxVolumeInRangeUpdatesPlayerAndPersists() throws Exception {
        MediaPlayer mockPlayer = mock(MediaPlayer.class);
        setPrivate("vfxPlayer", mockPlayer);

        service.setVFXVolume(0.3);

        verify(mockPlayer).setVolume(0.3);
        verify(pm).put(SoundService.KEY_VFX_VOL, 0.3);
        assertEquals(0.3, service.getVFXVolume(), 1e-6);
    }

    @Test
    void setVfxVolumeOutOfRangeIgnored() {
        service.setVFXVolume(1.5);
        verify(pm, never()).put(eq(SoundService.KEY_VFX_VOL), any());
        assertEquals(0.6, service.getVFXVolume(), 1e-6);
    }

    @Test
    void muteAndUnmuteMusic() throws Exception {
        // Ignore the invocation done in the constructor
        Mockito.clearInvocations(pm);

        MediaPlayer mockPlayer = mock(MediaPlayer.class);
        setPrivate("musicPlayer", mockPlayer);

        // mute
        service.setMusicMuted(true);
        verify(mockPlayer).stop();
        verify(mockPlayer).dispose();
        verify(pm).put(SoundService.KEY_MUSIC_MUTED, true);

        // un-mute
        SoundService spy = Mockito.spy(service);
        doNothing().when(spy).playMusic();
        spy.setMusicMuted(false);

        verify(spy).playMusic();
        verify(pm).put(SoundService.KEY_MUSIC_MUTED, false);
        assertFalse(spy.isMusicMuted());
    }

    @Test
    void playSoundEffectReturnsImmediatelyWhenMutedOrHeadless() {
        service.setVFXMuted(true);
        SoundEnum fx = mock(SoundEnum.class);
        service.playSoundEffect(fx);
        assertNull(getPrivate("vfxPlayer"));
    }

    @Test
    void stopMusicDisposesPlayer() throws Exception {
        MediaPlayer mockPlayer = mock(MediaPlayer.class);
        setPrivate("musicPlayer", mockPlayer);

        service.stopMusic();

        verify(mockPlayer).stop();
        verify(mockPlayer).dispose();
        assertNull(getPrivate("musicPlayer"));
    }

    /* helpers */

    private void setPrivate(String field, Object value) throws Exception {
        Field f = SoundService.class.getDeclaredField(field);
        f.setAccessible(true);
        f.set(service, value);
    }

    @SuppressWarnings("unchecked")
    private <T> T getPrivate(String field) {
        try {
            Field f = SoundService.class.getDeclaredField(field);
            f.setAccessible(true);
            return (T) f.get(service);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void setStatic(String field, boolean v) throws Exception {
        Field f = SoundService.class.getDeclaredField(field);
        f.setAccessible(true);
        f.setBoolean(null, v);
    }
}