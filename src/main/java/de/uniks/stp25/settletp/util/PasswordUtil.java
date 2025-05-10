package de.uniks.stp25.settletp.util;

/**
 * Utility class for password validation.
 */
public class PasswordUtil {

    /**
     * Validates the given password.
     *
     * @param password the password to validate
     * @return true if the password is valid, false otherwise
     */
    public static boolean isPasswordValid(String password) {
        // Check if the password is at least 8 characters long
        return password.length() >= 8;
    }

    /**
     * Checks if two passwords are identical.
     *
     * @param password1 the first password
     * @param password2 the second password
     * @return true if the passwords are identical, false otherwise
     */
    public static boolean arePasswordsIdentical(String password1, String password2) {
        // Check if the two passwords are identical
        return password1.equals(password2);
    }

}
