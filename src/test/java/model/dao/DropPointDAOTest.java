package model.dao;

import model.ConPool;
import model.bean.DropPoint;
import model.bean.enums.StatoDropPoint;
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
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class DropPointDAOTest {

    private DropPointDAO dao;
    private AutoCloseable mocks;

    @Mock private Connection connection;
    @Mock private PreparedStatement preparedStatement;
    @Mock private ResultSet resultSet;

    private MockedStatic<ConPool> mockedConPool;

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        dao = new DropPointDAO();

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

    private void setupFullDropPointResultSet(String stato) throws SQLException {
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true, false);
        when(resultSet.getLong("id")).thenReturn(10L);
        when(resultSet.getString("nome_attivita")).thenReturn("Bar Sport");
        when(resultSet.getString("email")).thenReturn("test@dao.it");
        when(resultSet.getString("password_hash")).thenReturn("hashDp");
        when(resultSet.getString("indirizzo")).thenReturn("Via Napoli 5");
        when(resultSet.getString("citta")).thenReturn("Salerno");
        when(resultSet.getString("provincia")).thenReturn("SA");
        when(resultSet.getString("telefono")).thenReturn("0890001112");
        when(resultSet.getString("orari_apertura")).thenReturn("08-20");
        when(resultSet.getString("descrizione")).thenReturn("Punto ritiro");
        when(resultSet.getBytes("immagine")).thenReturn(new byte[]{7, 8});
        when(resultSet.getString("immagine_content_type")).thenReturn("image/png");
        when(resultSet.getObject("latitudine", Double.class)).thenReturn(40.68);
        when(resultSet.getObject("longitudine", Double.class)).thenReturn(14.76);
        when(resultSet.getInt("ritiri_effettuati")).thenReturn(4);
        when(resultSet.getString("stato")).thenReturn(stato);
    }

    private DropPoint sampleDropPoint(byte[] img) {
        DropPoint dp = new DropPoint();
        dp.setId(15L);
        dp.setNomeAttivita("Bar Prova");
        dp.setEmail("bar@prova.it");
        dp.setPasswordHash("hash1");
        dp.setIndirizzo("Via Verdi 2");
        dp.setCitta("Salerno");
        dp.setProvincia("SA");
        dp.setTelefono("3339998887");
        dp.setOrariApertura("09-19");
        dp.setDescrizione("Descrizione");
        dp.setImmagine(img);
        dp.setImmagineContentType(img != null ? "image/jpeg" : null);
        dp.setLatitudine(40.5);
        dp.setLongitudine(14.5);
        dp.setRitiriEffettuati(2);
        dp.setStato(StatoDropPoint.IN_ATTESA);
        return dp;
    }

    @Test
    void testDoSave_ConImmagineESenzaImmagineEFallimento() throws SQLException {
        byte[] img = new byte[]{1, 2, 3};
        DropPoint dp = sampleDropPoint(img);

        when(preparedStatement.executeUpdate()).thenReturn(1);
        ResultSet generatedKeys = mock(ResultSet.class);
        when(preparedStatement.getGeneratedKeys()).thenReturn(generatedKeys);
        when(generatedKeys.next()).thenReturn(true);
        when(generatedKeys.getLong(1)).thenReturn(55L);

        assertTrue(dao.doSave(dp));
        assertEquals(55L, dp.getId());
        verify(preparedStatement).setString(1, "Bar Prova");
        verify(preparedStatement).setString(2, "bar@prova.it");
        verify(preparedStatement).setString(3, "hash1");
        verify(preparedStatement).setString(4, "Via Verdi 2");
        verify(preparedStatement).setString(5, "Salerno");
        verify(preparedStatement).setString(6, "SA");
        verify(preparedStatement).setString(7, "3339998887");
        verify(preparedStatement).setString(8, "09-19");
        verify(preparedStatement).setString(9, "Descrizione");
        verify(preparedStatement).setBytes(10, img);
        verify(preparedStatement).setString(11, "image/jpeg");
        verify(preparedStatement).setObject(12, 40.5);
        verify(preparedStatement).setObject(13, 14.5);
        verify(preparedStatement).setInt(14, 2);
        verify(preparedStatement).setString(15, "IN_ATTESA");

        // Senza immagine + result 0 + SQLException
        clearInvocations(preparedStatement);
        DropPoint senzaImg = sampleDropPoint(null);
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.doSave(senzaImg));
        verify(preparedStatement).setNull(10, Types.BLOB);
        verify(preparedStatement).setNull(11, Types.VARCHAR);

        assertFalse(dao.doSave(senzaImg));

        when(preparedStatement.executeUpdate()).thenThrow(new SQLException("DB error"));
        assertFalse(dao.doSave(senzaImg));
    }

    @Test
    void testDoRetrieveByEmailEId_TrovatoNonTrovatoEErrore() throws SQLException {
        setupFullDropPointResultSet("APPROVATO");

        DropPoint result = dao.doRetrieveByEmail("test@dao.it");
        verify(preparedStatement).setString(1, "test@dao.it");
        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertEquals("Bar Sport", result.getNomeAttivita());
        assertEquals("test@dao.it", result.getEmail());
        assertEquals("hashDp", result.getPasswordHash());
        assertEquals("Via Napoli 5", result.getIndirizzo());
        assertEquals("Salerno", result.getCitta());
        assertEquals("SA", result.getProvincia());
        assertEquals("0890001112", result.getTelefono());
        assertEquals("08-20", result.getOrariApertura());
        assertEquals("Punto ritiro", result.getDescrizione());
        assertArrayEquals(new byte[]{7, 8}, result.getImmagine());
        assertEquals("image/png", result.getImmagineContentType());
        assertEquals(40.68, result.getLatitudine());
        assertEquals(14.76, result.getLongitudine());
        assertEquals(4, result.getRitiriEffettuati());
        assertEquals(StatoDropPoint.APPROVATO, result.getStato());

        // Stato invalido -> fallback IN_ATTESA su doRetrieveById
        setupFullDropPointResultSet("STATO_IGNOTO");
        DropPoint byId = dao.doRetrieveById(10L);
        verify(preparedStatement).setLong(1, 10L);
        assertNotNull(byId);
        assertEquals(StatoDropPoint.IN_ATTESA, byId.getStato());

        // Non trovato e SQLException
        when(resultSet.next()).thenReturn(false);
        assertNull(dao.doRetrieveByEmail("no@dao.it"));
        assertNull(dao.doRetrieveById(404L));

        when(preparedStatement.executeQuery()).thenThrow(new SQLException("Query ko"));
        assertNull(dao.doRetrieveByEmail("err@dao.it"));
        assertNull(dao.doRetrieveById(500L));
    }

    @Test
    void testDoRetrieveAllApprovatiEByStato() throws SQLException {
        setupFullDropPointResultSet("APPROVATO");
        when(resultSet.next()).thenReturn(true, true, false);
        List<DropPoint> approvati = dao.doRetrieveAllApprovati();
        assertEquals(2, approvati.size());

        when(resultSet.next()).thenReturn(true, false);
        List<DropPoint> inAttesa = dao.doRetrieveByStato(StatoDropPoint.IN_ATTESA);
        verify(preparedStatement).setString(1, "IN_ATTESA");
        assertEquals(1, inAttesa.size());

        when(preparedStatement.executeQuery()).thenThrow(new SQLException("Errore"));
        assertTrue(dao.doRetrieveAllApprovati().isEmpty());
        assertTrue(dao.doRetrieveByStato(StatoDropPoint.RIFIUTATO).isEmpty());
    }

    @Test
    void testUpdateStato() throws SQLException {
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.updateStato(1L, StatoDropPoint.APPROVATO));
        verify(preparedStatement).setString(1, "APPROVATO");
        verify(preparedStatement).setLong(2, 1L);
        assertFalse(dao.updateStato(1L, StatoDropPoint.APPROVATO));

        when(preparedStatement.executeUpdate()).thenThrow(new SQLException("Errore"));
        assertFalse(dao.updateStato(1L, StatoDropPoint.RIFIUTATO));
    }

    @Test
    void testDoDeleteById() throws SQLException {
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.doDeleteById(5L));
        verify(preparedStatement).setLong(1, 5L);
        assertFalse(dao.doDeleteById(5L));

        when(preparedStatement.executeUpdate()).thenThrow(new SQLException("Errore"));
        assertFalse(dao.doDeleteById(5L));
    }

    @Test
    void testUpdateProfilo() throws SQLException {
        byte[] img = new byte[]{9};
        DropPoint conImg = sampleDropPoint(img);
        when(preparedStatement.executeUpdate()).thenReturn(1);

        assertTrue(dao.updateProfilo(conImg));
        verify(preparedStatement).setString(1, "Bar Prova");
        verify(preparedStatement).setString(2, "bar@prova.it");
        verify(preparedStatement).setString(3, "Via Verdi 2");
        verify(preparedStatement).setString(4, "Salerno");
        verify(preparedStatement).setString(5, "SA");
        verify(preparedStatement).setString(6, "3339998887");
        verify(preparedStatement).setString(7, "09-19");
        verify(preparedStatement).setBytes(8, img);
        verify(preparedStatement).setString(9, "image/jpeg");
        verify(preparedStatement).setLong(10, 15L);

        clearInvocations(preparedStatement);
        DropPoint senzaImg = sampleDropPoint(new byte[0]);
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.updateProfilo(senzaImg));
        verify(preparedStatement).setNull(8, Types.BLOB);
        verify(preparedStatement).setNull(9, Types.VARCHAR);
        assertFalse(dao.updateProfilo(senzaImg));

        when(preparedStatement.executeUpdate()).thenThrow(new SQLException("Update ko"));
        assertFalse(dao.updateProfilo(conImg));
    }

    @Test
    void testDoUpdateProfilo() throws SQLException {
        byte[] img = new byte[]{9};
        DropPoint conImg = sampleDropPoint(img);
        when(preparedStatement.executeUpdate()).thenReturn(1);
        assertTrue(dao.doUpdateProfilo(conImg));
        verify(preparedStatement).setString(1, "Bar Prova");
        verify(preparedStatement).setString(2, "Via Verdi 2");
        verify(preparedStatement).setString(3, "Salerno");
        verify(preparedStatement).setString(4, "SA");
        verify(preparedStatement).setString(5, "3339998887");
        verify(preparedStatement).setString(6, "09-19");
        verify(preparedStatement).setBytes(7, img);
        verify(preparedStatement).setString(8, "image/jpeg");
        verify(preparedStatement).setLong(9, 15L);

        clearInvocations(preparedStatement);
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.doUpdateProfilo(sampleDropPoint(null)));
        verify(preparedStatement).setNull(7, Types.BLOB);
        verify(preparedStatement).setNull(8, Types.VARCHAR);
        assertFalse(dao.doUpdateProfilo(sampleDropPoint(null)));

        when(preparedStatement.executeUpdate()).thenThrow(new SQLException("Update ko"));
        assertFalse(dao.doUpdateProfilo(conImg));
    }
}
