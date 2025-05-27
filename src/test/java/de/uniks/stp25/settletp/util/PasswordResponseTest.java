package de.uniks.stp25.settletp.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PasswordResponseTest {

    @Test
    void testTooShort() {
        assertEquals(
            PasswordResponse.TOO_SHORT,
            PasswordResponse.getFailedResponse("Ab1!"));
    }

    @Test
    void testNoUppercase() {
        assertEquals(
            PasswordResponse.NO_UPPERCASE,
            PasswordResponse.getFailedResponse("abc12345!"));
    }

    @Test
    void testNoLowercase() {
        assertEquals(
            PasswordResponse.NO_LOWERCASE,
            PasswordResponse.getFailedResponse("ABC12345!"));
    }

    @Test
    void testNoNumber() {
        assertEquals(
            PasswordResponse.NO_NUMBER,
            PasswordResponse.getFailedResponse("Abcdefgh!"));
    }

    @Test
    void testNoSpecial() {
        assertEquals(
            PasswordResponse.NO_SPECIAL,
            PasswordResponse.getFailedResponse("Abcdefg1"));
    }

    @Test
    void testNoSpace() {
        assertEquals(
            PasswordResponse.NO_SPACE,
            PasswordResponse.getFailedResponse("Abcde1! F"));
    }

    @Test
    void testValidPassword() {
        // Mindestens 8 Zeichen, ein Großbuchstabe, ein Kleinbuchstabe, eine Zahl, ein Sonderzeichen, kein Leerzeichen
        assertNull(PasswordResponse.getFailedResponse("Abcdef1!"));
    }

    @Test
    void testGetMessage() {
        assertTrue(PasswordResponse.NO_NUMBER.getMessage().contains("digit"));
        assertTrue(PasswordResponse.NO_SPECIAL.getMessage().contains("special character"));
    }
}