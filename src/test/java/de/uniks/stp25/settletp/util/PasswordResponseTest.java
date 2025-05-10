package de.uniks.stp25.settletp.util;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

public class PasswordResponseTest {

    @Test
    public void testTooShort() {
        String password = "Ab1!";
        PasswordResponse response = PasswordResponse.getFailedResponse(password);
        assertNotNull(response);
        assertEquals(PasswordResponse.TOO_SHORT, response);
        assertEquals("Password must be at least 8 characters long.", response.getMessage());
    }

    @Test
    public void testNoUppercase() {
        String password = "validpass1!";
        PasswordResponse response = PasswordResponse.getFailedResponse(password);
        assertNotNull(response);
        assertEquals(PasswordResponse.NO_UPPERCASE, response);
        assertEquals("Password must contain at least one uppercase letter (A–Z).",
            response.getMessage());
    }

    @Test
    public void testNoLowercase() {
        String password = "VALIDPASS1!";
        PasswordResponse response = PasswordResponse.getFailedResponse(password);
        assertNotNull(response);
        assertEquals(PasswordResponse.NO_LOWERCASE, response);
        assertEquals("Password must contain at least one lowercase letter (a–z).",
            response.getMessage());
    }

    @Test
    public void testNoNumber() {
        String password = "ValidPass!";
        PasswordResponse response = PasswordResponse.getFailedResponse(password);
        assertNotNull(response);
        assertEquals(PasswordResponse.NO_NUMBER, response);
        assertEquals("Password must contain at least one digit (0–9).", response.getMessage());
    }

    @Test
    public void testNoSpecial() {
        String password = "ValidPass1";
        PasswordResponse response = PasswordResponse.getFailedResponse(password);
        assertNotNull(response);
        assertEquals(PasswordResponse.NO_SPECIAL, response);
        assertEquals("Password must contain at least one special character (e.g., !, @, #, $, %…).",
            response.getMessage());
    }

    @Test
    public void testNoSpace() {
        String password = "Valid Pass1!";
        PasswordResponse response = PasswordResponse.getFailedResponse(password);
        assertNotNull(response);
        assertEquals(PasswordResponse.NO_SPACE, response);
        assertEquals("Password must not contain spaces.", response.getMessage());
    }

    @Test
    public void testValidPasswordReturnsNull() {
        String password = "ValidPass1!";
        PasswordResponse response = PasswordResponse.getFailedResponse(password);
        assertNull(response, "Valid password should return null");
    }

    @Test
    public void testEnumMessageGetter() {
        for (PasswordResponse response : PasswordResponse.values()) {
            assertNotNull(response.getMessage());
            assertFalse(response.getMessage().isEmpty());
        }
    }
}
