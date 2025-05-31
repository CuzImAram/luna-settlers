package de.uniks.stp25.settletp.util;

import java.util.function.Predicate;

public enum PasswordResponse {
    TOO_SHORT("Password must be at least 8 characters long.", string -> string.length() < 8),
    NO_UPPERCASE("Password must contain at least one uppercase letter (A–Z).",
        string -> string.chars().noneMatch(Character::isUpperCase)),
    NO_LOWERCASE("Password must contain at least one lowercase letter (a–z).",
        string -> string.chars().noneMatch(Character::isLowerCase)),
    NO_NUMBER("Password must contain at least one digit (0–9).",
        string -> string.chars().noneMatch(Character::isDigit)),
    NO_SPECIAL("Password must contain at least one special character (e.g., !, @, #, $, %…).",
        string -> string.chars()
            .noneMatch(ch -> "!@#$%^&*()_+-=[]{}|;':\",.<>?/`~".indexOf(ch) >= 0)),
    NO_SPACE("Password must not contain spaces.", string -> string.contains(" "));


    final String message;
    final Predicate<String> validator;

    PasswordResponse(String message, Predicate<String> validator) {
        this.message = message;
        this.validator = validator;
    }


    /**
     * Returns the first failed password response for the given password.
     *
     * @param password the password to validate
     * @return the first failed password response, or null if all validations pass
     */
    public static PasswordResponse getFailedResponse(String password) {
        for (PasswordResponse response : PasswordResponse.values()) {
            if (response.validator.test(password)) {
                return response;
            }
        }
        return null;
    }

    public String getMessage() {
        return message;
    }
}
