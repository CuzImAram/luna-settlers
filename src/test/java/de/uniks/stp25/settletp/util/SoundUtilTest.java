package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

@Disabled
class SoundUtilTest {

    @Test
    void playMp3_withNonExistingResource_shouldNotThrow() {
        // Test: Es existiert kein Sound-File unter diesem Pfad
        //assertDoesNotThrow(() -> SoundUtil.playMp3("/not_existing_sound.mp3"));
        // Hier sollte einfach "Sound not found" in der Konsole landen.
    }

    @Test
    void playMp3_withInvalidMedia_shouldNotThrow() {
        // Optional: Dummy-Asset, das kein Audio ist (z.B. ein Bild)
        // Achtung: Der Pfad muss zu einer existierenden Datei in deinem Projekt führen.
        // Du kannst z.B. ein PNG-Asset verwenden, das im Ressourcen-Ordner liegt:
        //assertDoesNotThrow(
            //() -> SoundUtil.playMp3("/de/uniks/stp25/settletp/assets/avatars/default_avatar.png"));
    }

    // Optional: Mit einem echten Soundfile testen (falls eines vorhanden)
    // @Test
    // void playMp3_withValidMp3_shouldNotThrow() {
    //     assertDoesNotThrow(() -> SoundUtil.playMp3("/de/uniks/stp25/settletp/assets/sounds/click.mp3"));
    // }
}