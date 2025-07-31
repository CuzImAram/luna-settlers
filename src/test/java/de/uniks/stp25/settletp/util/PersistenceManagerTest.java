package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PersistenceManager} focusing on the public API and the
 * contract that data is written to and read from the file system. To keep the
 * tests isolated the original data file ( if it exists ) is backed up before
 * every test and restored afterwards.
 */
public class PersistenceManagerTest {

    private static final Path SETTINGS = Path.of("data/Settings.json");
    private Path backup;

    @BeforeEach
    void backupExistingSettingsFile() throws IOException {
        if (Files.exists(SETTINGS)) {
            backup = Files.createTempFile("Settings", ".json.bak");
            Files.copy(SETTINGS, backup, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
        // Always start with a clean state that "load" treats as non-existent.
        Files.deleteIfExists(SETTINGS);
    }

    @AfterEach
    void restoreSettingsFile() throws IOException {
        Files.deleteIfExists(SETTINGS);
        if (backup != null && Files.exists(backup)) {
            Files.createDirectories(SETTINGS.getParent());
            Files.copy(backup, SETTINGS);
            Files.deleteIfExists(backup);
            backup = null;
        }
    }

    @Test
    @DisplayName("put / get / contains / remove work and survive a JVM restart")
    void testBasicCrudAndPersistence() {
        PersistenceManager pm = new PersistenceManager();

        // Nothing stored yet -> not contained, default for Boolean is false, other types null
        assertFalse(pm.contains("unknown"));
        assertFalse(pm.get("unknown", Boolean.class));
        assertNull(pm.get("unknown", String.class));

        // Store different value types
        pm.put("int", 42);
        pm.put("string", "hello");
        pm.put("bool", true);

        assertTrue(pm.contains("int"));
        assertEquals(42, pm.get("int", Integer.class));
        assertEquals("hello", pm.get("string", String.class));
        assertTrue(pm.get("bool", Boolean.class));

        // Remove again
        pm.remove("int");
        assertFalse(pm.contains("int"));
        assertNull(pm.get("int", Integer.class));

        // Create a *new* instance which triggers "load" -> values must persist
        PersistenceManager reloaded = new PersistenceManager();
        assertEquals("hello", reloaded.get("string", String.class));
        assertTrue(reloaded.get("bool", Boolean.class));
        assertFalse(reloaded.contains("int"));
    }
}

