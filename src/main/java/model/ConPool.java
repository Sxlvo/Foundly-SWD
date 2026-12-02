package model;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.function.Function;

public class ConPool {
    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("Driver MySQL non trovato", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        Function<String, String> env = System::getenv;
        return getConnection(env);
    }

    static Connection getConnection(Function<String, String> envReader) throws SQLException {
        return DriverManager.getConnection(
                requiredEnv("DB_URL", envReader),
                requiredEnv("DB_USER", envReader),
                requiredEnv("DB_PASSKEY", envReader)
        );
    }

    private static String requiredEnv(String name, Function<String, String> envReader) throws SQLException {
        String value = envReader.apply(name);
        if (value == null || value.isBlank()) {
            throw new SQLException("Variabile di configurazione mancante: " + name);
        }
        return value;
    }
}
