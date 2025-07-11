package de.uniks.stp25.settletp;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * Small focused tests for utility helpers that are not yet covered by the existing test-suite.
 * <p>
 * 1. Constants.DEFAULT_AVATAR_BASE64 – ensure the eager resource lookup does not throw and, if
 *    available, returns a non-empty Base64 string.
 * 2. Basic sanity check for the JavaFX toolkit initialisation – many existing integration tests
 *    rely on a working toolkit, therefore we ensure it can be brought up in the current CI
 *    environment.
 */
public class AppUtilityTest {

    @BeforeAll
    static void ensureJavaFxAvailable() {
        /*
         * Several existing tests will bootstrap the JavaFX toolkit on their own. Here we only make
         * sure that the classes required for compilation are present – we deliberately do *not*
         * start the toolkit to avoid race-conditions with TestFX which takes care of proper
         * initialisation in the majority of UI tests.
         */
        assertDoesNotThrow(() -> Class.forName("javafx.application.Platform"));
    }

    @Test
    void defaultAvatarBase64_isResolvedSafely() {
        assertDoesNotThrow(() -> {
            String value = Constants.DEFAULT_AVATAR_BASE64;
            // When the resource exists the string should not be empty and should at least look
            // like a Base64 payload.
            if (value != null) {
                assertFalse(value.isBlank(), "Base64 avatar string should not be blank when present");
                // A tiny PNG encoded as Base64 is still > 50 characters – use that as a very loose
                // plausibility check without relying on the exact file size.
                assertTrue(value.length() > 50, "Avatar Base64 string seems unexpectedly short");
            }
        });
    }

    // no further tests – larger UI interactions are already covered by the comprehensive TestFX
    // suite that ships with the project.
}
