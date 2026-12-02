package model;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ConPoolTest {

    @Test
    void testGetConnection_Successo() throws SQLException {
        Connection mockCon = mock(Connection.class);
        Map<String, String> env = Map.of(
                "DB_URL", "jdbc:mysql://localhost:3306/foundly",
                "DB_USER", "foundlyapp",
                "DB_PASSKEY", "segreto123"
        );

        try (MockedStatic<DriverManager> dm = Mockito.mockStatic(DriverManager.class)) {
            dm.when(() -> DriverManager.getConnection(
                    "jdbc:mysql://localhost:3306/foundly", "foundlyapp", "segreto123"))
                    .thenReturn(mockCon);

            Connection result = ConPool.getConnection(env::get);
            assertSame(mockCon, result);
        }
    }

    @Test
    void testGetConnection_VariabileNull() {
        Map<String, String> env = Map.of("DB_URL", "jdbc:mysql://localhost:3306/foundly");

        SQLException ex = assertThrows(SQLException.class, () -> ConPool.getConnection(env::get));
        assertEquals("Variabile di configurazione mancante: DB_USER", ex.getMessage());
    }

    @Test
    void testGetConnection_VariabileVuota() {
        Map<String, String> env = Map.of(
                "DB_URL", "jdbc:mysql://localhost:3306/foundly",
                "DB_USER", "foundlyapp",
                "DB_PASSKEY", "   "
        );

        SQLException ex = assertThrows(SQLException.class, () -> ConPool.getConnection(env::get));
        assertEquals("Variabile di configurazione mancante: DB_PASSKEY", ex.getMessage());
    }

    @Test
    void testGetConnection_DefaultSystemEnvMancante() {
        org.junit.jupiter.api.Assertions.assertNotNull(new ConPool());
        if (System.getenv("DB_URL") == null || System.getenv("DB_USER") == null || System.getenv("DB_PASSKEY") == null) {
            SQLException ex = assertThrows(SQLException.class, ConPool::getConnection);
            assertTrue(ex.getMessage().contains("Variabile di configurazione mancante"));
        }
    }
}
