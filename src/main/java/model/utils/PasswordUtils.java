package model.utils;

import org.mindrot.jbcrypt.BCrypt;

import java.util.regex.Pattern;

public class PasswordUtils {
    private static final Pattern CREDENTIAL_REGEX = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&._#-])[A-Za-z\\d@$!%*?&._#-]{8,72}$");
    private static final Pattern EMAIL_REGEX = Pattern.compile(
            "^[^@\\s]{1,100}@[^@\\s.]{1,100}(?:\\.[^@\\s.]{1,100}){1,50}$");

    public static String hashPassword(String password) {
        return BCrypt.hashpw(password, BCrypt.gensalt(12));
    }

    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        if (hashedPassword == null || !hashedPassword.startsWith("$2a$")) {
            throw new IllegalArgumentException("Hash non valido");
        }
        return BCrypt.checkpw(plainPassword, hashedPassword);
    }

    public static boolean isValidCredentialFormat(String value) {
        return CREDENTIAL_REGEX.matcher(value).matches();
    }

    public static boolean isValidEmailFormat(String email) {
        return EMAIL_REGEX.matcher(email).matches();
    }
}