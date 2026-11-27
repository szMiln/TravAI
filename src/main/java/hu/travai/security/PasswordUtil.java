
package hu.travai.security;

import org.mindrot.jbcrypt.BCrypt;

import java.nio.charset.StandardCharsets;

public final class PasswordUtil {

    private static final int BCRYPT_ROUNDS = 12;

    private PasswordUtil() {
    }

    public static String hashPassword(String password) {

        if (!isValidPassword(password)) {
            throw new IllegalArgumentException(
                    "Invalid password."
            );
        }

        return BCrypt.hashpw(
                password,
                BCrypt.gensalt(BCRYPT_ROUNDS)
        );
    }

    public static boolean verifyPassword(
            String password,
            String passwordHash
    ) {

        if (password == null || passwordHash == null) {
            return false;
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            return false;
        }

        try {
            return BCrypt.checkpw(password, passwordHash);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public static boolean isValidPassword(String password) {

        return password != null
                && password.length() >= 8
                && password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }
}
