package model.dao;

import model.ConPool;
import model.bean.Utente;
import model.bean.enums.Ruolo;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.mockito.MockitoAnnotations;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class UtenteDAOTest {

    private UtenteDAO dao;
    private AutoCloseable mocks;

    @Mock private Connection connection;
    @Mock private PreparedStatement preparedStatement;
    @Mock private ResultSet resultSet;
    @Mock private ResultSet generatedKeys;

    private MockedStatic<ConPool> mockedConPool;

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        dao = new UtenteDAO();

        mockedConPool = Mockito.mockStatic(ConPool.class);
        mockedConPool.when(ConPool::getConnection).thenReturn(connection);

        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement);
        when(connection.prepareStatement(anyString(), anyInt())).thenReturn(preparedStatement);
    }

    @AfterEach
    void tearDown() throws Exception {
        mockedConPool.close();
        mocks.close();
    }

    private void setupResultSet(String ruolo) throws SQLException {
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true, false);

        when(resultSet.getLong("id")).thenReturn(1L);
        when(resultSet.getString("username")).thenReturn("mario99");
        when(resultSet.getString("email")).thenReturn("mario@email.it");
        when(resultSet.getString("password_hash")).thenReturn("hash123");
        when(resultSet.getString("nome")).thenReturn("Mario");
        when(resultSet.getString("cognome")).thenReturn("Rossi");
        when(resultSet.getString("telefono")).thenReturn("3331234567");
        when(resultSet.getBytes("immagine_profilo")).thenReturn(new byte[]{1, 2, 3});
        when(resultSet.getString("immagine_profilo_content_type")).thenReturn("image/jpeg");
        when(resultSet.getInt("punteggio")).thenReturn(100);
        when(resultSet.getString("ruolo")).thenReturn(ruolo);
        when(resultSet.getString("badge")).thenReturn("DETECTIVE");
    }

    @Test
    void testDoSaveConImmagine() throws SQLException {
        byte[] img = new byte[]{10, 20};
        Utente u = new Utente();
        u.setUsername("luigi");
        u.setEmail("luigi@test.it");
        u.setPasswordHash("hashL");
        u.setNome("Luigi");
        u.setCognome("Verdi");
        u.setTelefono("3330001112");
        u.setImmagineProfilo(img);
        u.setImmagineProfiloContentType("image/png");
        u.setRuolo(Ruolo.UTENTE_BASE);
        u.setPunteggio(5);
        u.setBadge("OCCHIO_DI_FALCO");

        when(preparedStatement.executeUpdate()).thenReturn(1);
        when(preparedStatement.getGeneratedKeys()).thenReturn(generatedKeys);
        when(generatedKeys.next()).thenReturn(true);
        when(generatedKeys.getLong(1)).thenReturn(55L);

        assertTrue(dao.doSave(u));
        assertEquals(55L, u.getId());
        verify(preparedStatement).setString(1, "luigi");
        verify(preparedStatement).setString(2, "luigi@test.it");
        verify(preparedStatement).setString(3, "hashL");
        verify(preparedStatement).setString(4, "Luigi");
        verify(preparedStatement).setString(5, "Verdi");
        verify(preparedStatement).setString(6, "3330001112");
        verify(preparedStatement).setBytes(7, img);
        verify(preparedStatement).setString(8, "image/png");
        verify(preparedStatement).setInt(9, 5);
        verify(preparedStatement).setString(10, "UTENTE_BASE");
        verify(preparedStatement).setString(11, "OCCHIO_DI_FALCO");
    }

    @Test
    void testDoSaveSenzaImmagineEZero() throws SQLException {
        Utente u = new Utente();
        u.setUsername("toad");
        u.setImmagineProfilo(null);
        u.setRuolo(Ruolo.UTENTE_BASE);

        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        when(preparedStatement.getGeneratedKeys()).thenReturn(generatedKeys);
        when(generatedKeys.next()).thenReturn(true);
        when(generatedKeys.getLong(1)).thenReturn(56L);

        assertTrue(dao.doSave(u));
        verify(preparedStatement).setNull(7, Types.BLOB);
        verify(preparedStatement).setNull(8, Types.VARCHAR);
        assertFalse(dao.doSave(u));
    }

    @Test
    void testDoSaveException() throws SQLException {
        Utente u = new Utente();
        SQLException errore = new SQLException("Tabella utente mancante", "42S02", 1146);
        when(connection.prepareStatement(anyString(), anyInt())).thenThrow(errore);
        assertSame(errore, assertThrows(SQLException.class, () -> dao.doSave(u)));
    }

    @Test
    void testDoRetrieveByEmail() throws SQLException {
        setupResultSet("UTENTE_BASE");
        Utente u = dao.doRetrieveByEmail("mario@email.it");
        verify(preparedStatement).setString(1, "mario@email.it");
        assertNotNull(u);
        assertEquals(1L, u.getId());
        assertEquals("mario99", u.getUsername());
        assertEquals("mario@email.it", u.getEmail());
        assertEquals("hash123", u.getPasswordHash());
        assertEquals("Mario", u.getNome());
        assertEquals("Rossi", u.getCognome());
        assertEquals("3331234567", u.getTelefono());
        assertArrayEquals(new byte[]{1, 2, 3}, u.getImmagineProfilo());
        assertEquals("image/jpeg", u.getImmagineProfiloContentType());
        assertEquals(100, u.getPunteggio());
        assertEquals(Ruolo.UTENTE_BASE, u.getRuolo());
        assertEquals("DETECTIVE", u.getBadge());
    }

    @Test
    void testDoRetrieveByUsernameERuoloNull() throws SQLException {
        setupResultSet(null);
        Utente byUser = dao.doRetrieveByUsername("mario99");
        verify(preparedStatement).setString(1, "mario99");
        assertNotNull(byUser);
        assertNull(byUser.getRuolo());
    }

    @Test
    void testDoRetrieveById() throws SQLException {
        setupResultSet("ADMIN");
        Utente byId = dao.doRetrieveById(1L);
        verify(preparedStatement).setLong(1, 1L);
        assertEquals(Ruolo.ADMIN, byId.getRuolo());
    }

    @Test
    void testDoRetrieveAllByPunteggio() throws SQLException {
        setupResultSet("UTENTE_BASE");
        assertEquals(1, dao.doRetrieveAllByPunteggio().size());
    }

    @Test
    void testDoRetrieveAll() throws SQLException {
        setupResultSet("UTENTE_BASE");
        assertEquals(1, dao.doRetrieveAll().size());
    }

    @Test
    void testRetrieveNonTrovatoESQLException() throws SQLException {
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(false);
        assertNull(dao.doRetrieveByEmail("no@email.it"));
        assertNull(dao.doRetrieveByUsername("nessuno"));
        assertNull(dao.doRetrieveById(99L));

        when(preparedStatement.executeQuery()).thenThrow(new SQLException("Query ko"));
        assertNull(dao.doRetrieveByEmail("err@email.it"));
        assertNull(dao.doRetrieveByUsername("err"));
        assertNull(dao.doRetrieveById(99L));
        assertTrue(dao.doRetrieveAllByPunteggio().isEmpty());
        assertTrue(dao.doRetrieveAll().isEmpty());
    }

    @Test
    void testUpdateProfiloConImmagine() throws SQLException {
        byte[] img = new byte[]{1};
        Utente u = new Utente();
        u.setId(1L);
        u.setUsername("NewUser");
        u.setNome("Mario");
        u.setCognome("Rossi");
        u.setImmagineProfilo(img);
        u.setImmagineProfiloContentType("image/png");

        when(preparedStatement.executeUpdate()).thenReturn(1);
        assertTrue(dao.updateProfilo(u));
        verify(preparedStatement).setString(1, "NewUser");
        verify(preparedStatement).setString(2, "Mario");
        verify(preparedStatement).setString(3, "Rossi");
        verify(preparedStatement).setBytes(4, img);
        verify(preparedStatement).setString(5, "image/png");
        verify(preparedStatement).setLong(6, 1L);
    }

    @Test
    void testUpdateProfiloSenzaImmagine() throws SQLException {
        Utente u = new Utente();
        u.setId(1L);
        u.setImmagineProfilo(new byte[0]);
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.updateProfilo(u));
        verify(preparedStatement).setNull(4, Types.BLOB);
        verify(preparedStatement).setNull(5, Types.VARCHAR);
        assertFalse(dao.updateProfilo(u));
    }

    @Test
    void testUpdatePasswordByEmail() throws SQLException {
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.updatePasswordByEmail("email@test.it", "newHash"));
        verify(preparedStatement).setString(1, "newHash");
        verify(preparedStatement).setString(2, "email@test.it");
        assertFalse(dao.updatePasswordByEmail("email@test.it", "newHash"));
    }

    @Test
    void testUpdatePunteggioEBadge() throws SQLException {
        Utente u = new Utente();
        u.setId(1L);
        u.setPunteggio(500);
        u.setBadge("SHERLOCK_HOLMES");
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.updatePunteggioEBadge(u));
        verify(preparedStatement).setInt(1, 500);
        verify(preparedStatement).setString(2, "SHERLOCK_HOLMES");
        verify(preparedStatement).setLong(3, 1L);
        assertFalse(dao.updatePunteggioEBadge(u));
    }

    @Test
    void testDeleteByIdESQLExceptionUpdate() throws SQLException {
        Utente u = new Utente();
        u.setId(1L);
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.deleteById(1L));
        verify(preparedStatement).setLong(1, 1L);
        assertFalse(dao.deleteById(1L));

        when(preparedStatement.executeUpdate()).thenThrow(new SQLException("Update ko"));
        assertFalse(dao.updateProfilo(u));
        assertFalse(dao.updatePasswordByEmail("a", "b"));
        assertFalse(dao.updatePunteggioEBadge(u));
        assertFalse(dao.deleteById(1L));
    }
}
