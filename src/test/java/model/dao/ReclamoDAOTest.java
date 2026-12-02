package model.dao;

import model.ConPool;
import model.bean.Reclamo;
import model.bean.enums.StatoReclamo;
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
import java.sql.Timestamp;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ReclamoDAOTest {

    private ReclamoDAO dao;
    private AutoCloseable mocks;

    @Mock private Connection connection;
    @Mock private PreparedStatement preparedStatement;
    @Mock private ResultSet resultSet;

    private MockedStatic<ConPool> mockedConPool;

    private final Timestamp tsRichiesta = new Timestamp(10000L);
    private final Timestamp tsDeposito = new Timestamp(20000L);
    private final Timestamp tsRitiro = new Timestamp(30000L);

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        dao = new ReclamoDAO();

        mockedConPool = Mockito.mockStatic(ConPool.class);
        mockedConPool.when(ConPool::getConnection).thenReturn(connection);
        when(connection.prepareStatement(anyString())).thenReturn(preparedStatement);
    }

    @AfterEach
    void tearDown() throws Exception {
        mockedConPool.close();
        mocks.close();
    }

    private void setupResultSetStandard() throws SQLException {
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true, false);

        when(resultSet.getLong("id")).thenReturn(1L);
        when(resultSet.getLong("id_segnalazione")).thenReturn(10L);
        when(resultSet.getLong("id_utente_richiedente")).thenReturn(5L);
        when(resultSet.getString("risposta_verifica1")).thenReturn("Risp1");
        when(resultSet.getString("risposta_verifica2")).thenReturn("Risp2");
        when(resultSet.getTimestamp("data_richiesta")).thenReturn(tsRichiesta);
        when(resultSet.getTimestamp("data_deposito")).thenReturn(tsDeposito);
        when(resultSet.getTimestamp("data_ritiro")).thenReturn(tsRitiro);
        when(resultSet.getBoolean("conferma_finder")).thenReturn(true);
        when(resultSet.getBoolean("conferma_owner")).thenReturn(true);
        when(resultSet.getString("codice_consegna")).thenReturn("ABC-123");
        when(resultSet.getString("stato")).thenReturn("ACCETTATO");
    }

    @Test
    void testDoSave_SuccessoZeroESQLException() throws SQLException {
        Reclamo r = new Reclamo();
        r.setIdSegnalazione(10L);
        r.setIdUtenteRichiedente(5L);
        r.setRispostaVerifica1("Risp1");
        r.setRispostaVerifica2("Risp2");

        when(preparedStatement.executeUpdate()).thenReturn(1, 0);

        assertTrue(dao.doSave(r));
        verify(preparedStatement).setLong(1, 10L);
        verify(preparedStatement).setLong(2, 5L);
        verify(preparedStatement).setString(3, "Risp1");
        verify(preparedStatement).setString(4, "Risp2");
        verify(preparedStatement).setString(5, "IN_ATTESA");
        verify(preparedStatement).setTimestamp(eq(6), any(Timestamp.class));

        assertFalse(dao.doSave(r));

        when(preparedStatement.executeUpdate()).thenThrow(new SQLException("DB ko"));
        assertFalse(dao.doSave(r));
    }

    @Test
    void testConfermaFinder() throws SQLException {
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.confermaFinder(1L));
        verify(preparedStatement).setLong(1, 1L);
        assertFalse(dao.confermaFinder(1L));
    }

    @Test
    void testConfermaOwner() throws SQLException {
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.confermaOwner(2L));
        verify(preparedStatement).setLong(1, 2L);
        assertFalse(dao.confermaOwner(2L));
    }

    @Test
    void testAccettaReclamo() throws SQLException {
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.accettaReclamo(3L, "NEW-CODE"));
        verify(preparedStatement).setString(1, "NEW-CODE");
        verify(preparedStatement).setLong(2, 3L);
        assertFalse(dao.accettaReclamo(3L, "NEW-CODE"));
    }

    @Test
    void testRifiutaReclamo() throws SQLException {
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.rifiutaReclamo(4L));
        verify(preparedStatement).setLong(1, 4L);
        assertFalse(dao.rifiutaReclamo(4L));
    }

    @Test
    void testMarcaDepositoEMarcaRitiro() throws SQLException {
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.marcaDeposito(5L));
        verify(preparedStatement).setLong(1, 5L);
        assertFalse(dao.marcaDeposito(5L));

        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.marcaRitiro(6L));
        verify(preparedStatement).setLong(1, 6L);
        assertFalse(dao.marcaRitiro(6L));
    }

    @Test
    void testSetDataDepositoERitiroIfNull() throws SQLException {
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.setDataDepositoIfNull(7L));
        verify(preparedStatement).setLong(1, 7L);
        assertFalse(dao.setDataDepositoIfNull(7L));

        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.setDataRitiroIfNull(8L));
        verify(preparedStatement).setLong(1, 8L);
        assertFalse(dao.setDataRitiroIfNull(8L));
    }

    @Test
    void testAggiornamentiSQLException() throws SQLException {
        when(preparedStatement.executeUpdate()).thenThrow(new SQLException("Update ko"));
        assertFalse(dao.confermaFinder(1L));
        assertFalse(dao.confermaOwner(1L));
        assertFalse(dao.accettaReclamo(1L, "X"));
        assertFalse(dao.rifiutaReclamo(1L));
        assertFalse(dao.marcaDeposito(1L));
        assertFalse(dao.marcaRitiro(1L));
        assertFalse(dao.setDataDepositoIfNull(1L));
        assertFalse(dao.setDataRitiroIfNull(1L));
    }

    @Test
    void testMetodiRetrieveEMappingCompleto() throws SQLException {
        setupResultSetStandard();

        Reclamo r = dao.doRetrieveByCodice("ABC-123");
        verify(preparedStatement).setString(1, "ABC-123");
        assertNotNull(r);
        assertEquals(1L, r.getId());
        assertEquals(10L, r.getIdSegnalazione());
        assertEquals(5L, r.getIdUtenteRichiedente());
        assertEquals("Risp1", r.getRispostaVerifica1());
        assertEquals("Risp2", r.getRispostaVerifica2());
        assertEquals(tsRichiesta, r.getDataRichiesta());
        assertEquals(tsDeposito, r.getDataDeposito());
        assertEquals(tsRitiro, r.getDataRitiro());
        assertTrue(r.isConfermaFinder());
        assertTrue(r.isConfermaOwner());
        assertEquals("ABC-123", r.getCodiceConsegna());
        assertEquals(StatoReclamo.ACCETTATO, r.getStato());

        setupResultSetStandard();
        assertNotNull(dao.doRetrieveById(1L));
        verify(preparedStatement).setLong(1, 1L);

        setupResultSetStandard();
        assertNotNull(dao.doRetrieveBySegnalazioneAndUtente(10L, 5L));
        verify(preparedStatement).setLong(1, 10L);
        verify(preparedStatement).setLong(2, 5L);

        setupResultSetStandard();
        assertNotNull(dao.doRetrieveByCodiceAndDropPoint("CODE", 100L));
        verify(preparedStatement).setString(1, "CODE");
        verify(preparedStatement).setLong(2, 100L);

        setupResultSetStandard();
        List<Reclamo> bySeg = dao.doRetrieveBySegnalazione(10L);
        assertEquals(1, bySeg.size());

        // Casi non trovato + SQLException
        when(resultSet.next()).thenReturn(false);
        assertNull(dao.doRetrieveByCodice("NO"));
        assertNull(dao.doRetrieveById(99L));
        assertNull(dao.doRetrieveBySegnalazioneAndUtente(9L, 9L));
        assertNull(dao.doRetrieveByCodiceAndDropPoint("NO", 9L));

        when(preparedStatement.executeQuery()).thenThrow(new SQLException("Read ko"));
        assertNull(dao.doRetrieveByCodice("ERR"));
        assertNull(dao.doRetrieveById(99L));
        assertNull(dao.doRetrieveBySegnalazioneAndUtente(9L, 9L));
        assertNull(dao.doRetrieveByCodiceAndDropPoint("ERR", 9L));
        assertTrue(dao.doRetrieveBySegnalazione(10L).isEmpty());
    }

    @Test
    void testDoRetrieveByRichiedente_ConESenzaImmagineEErrore() throws SQLException {
        setupResultSetStandard();
        when(resultSet.next()).thenReturn(true, true, false);
        when(resultSet.getString("seg_titolo")).thenReturn("Zaino", "Chiavi");
        when(resultSet.getString("seg_immagine")).thenReturn("imgBytes", (String) null);

        List<Reclamo> list = dao.doRetrieveByRichiedente(5L);
        verify(preparedStatement).setLong(1, 5L);
        assertEquals(2, list.size());
        assertEquals("Zaino", list.get(0).getTitoloSegnalazione());
        assertNotNull(list.get(0).getImmagineSegnalazione());
        assertNull(list.get(1).getImmagineSegnalazione());

        when(preparedStatement.executeQuery()).thenThrow(new SQLException("Join ko"));
        assertTrue(dao.doRetrieveByRichiedente(5L).isEmpty());
    }

    @Test
    void testCountDepositiEConsegneEMapRowFallback() throws SQLException {
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true, false);
        when(resultSet.getInt("cnt")).thenReturn(5);

        assertEquals(5, dao.countDepositiAttiviByDropPoint(50L));
        verify(preparedStatement).setLong(1, 50L);
        assertEquals(0, dao.countDepositiAttiviByDropPoint(50L));

        when(resultSet.next()).thenReturn(true, false);
        when(resultSet.getInt("cnt")).thenReturn(10);
        assertEquals(10, dao.countConsegneCompletateByDropPoint(50L));
        assertEquals(0, dao.countConsegneCompletateByDropPoint(50L));

        setupResultSetStandard();
        when(resultSet.getString("stato")).thenReturn("STATO_INESISTENTE");
        Reclamo r = dao.doRetrieveById(1L);
        assertEquals(StatoReclamo.IN_ATTESA, r.getStato());

        when(preparedStatement.executeQuery()).thenThrow(new SQLException("Count ko"));
        assertEquals(0, dao.countDepositiAttiviByDropPoint(50L));
        assertEquals(0, dao.countConsegneCompletateByDropPoint(50L));
    }
}
