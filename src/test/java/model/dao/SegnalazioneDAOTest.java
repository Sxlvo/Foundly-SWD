package model.dao;

import model.ConPool;
import model.bean.Segnalazione;
import model.bean.SegnalazioneAnimale;
import model.bean.SegnalazioneOggetto;
import model.bean.enums.CategoriaOggetto;
import model.bean.enums.ModalitaConsegna;
import model.bean.enums.StatoSegnalazione;
import model.bean.enums.TipoSegnalazione;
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
import java.sql.Types;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class SegnalazioneDAOTest {

    private SegnalazioneDAO dao;
    private AutoCloseable mocks;

    @Mock private Connection connection;
    @Mock private PreparedStatement preparedStatement;
    @Mock private ResultSet resultSet;
    @Mock private ResultSet generatedKeys;

    private MockedStatic<ConPool> mockedConPool;
    private final Timestamp tsRitrovamento = new Timestamp(15000L);
    private final Timestamp tsPubblicazione = new Timestamp(25000L);

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        dao = new SegnalazioneDAO();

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

    private void setupResultSet(String tipo, byte[] img) throws SQLException {
        when(preparedStatement.executeQuery()).thenReturn(resultSet);
        when(resultSet.next()).thenReturn(true, false);

        when(resultSet.getLong("id")).thenReturn(100L);
        when(resultSet.getLong("id_utente")).thenReturn(1L);
        when(resultSet.getString("titolo")).thenReturn("Titolo Test");
        when(resultSet.getString("descrizione")).thenReturn("Desc Test");
        when(resultSet.getTimestamp("data_ritrovamento")).thenReturn(tsRitrovamento);
        when(resultSet.getString("luogo_ritrovamento")).thenReturn("Piazza Corso");
        when(resultSet.getString("citta")).thenReturn("Salerno");
        when(resultSet.getString("provincia")).thenReturn("SA");
        when(resultSet.getObject("latitudine", Double.class)).thenReturn(40.68);
        when(resultSet.getObject("longitudine", Double.class)).thenReturn(14.76);
        when(resultSet.getBytes("immagine")).thenReturn(img);
        when(resultSet.getString("immagine_content_type")).thenReturn(img != null ? "image/png" : null);
        when(resultSet.getString("domanda_verifica1")).thenReturn("Dom1?");
        when(resultSet.getString("domanda_verifica2")).thenReturn("Dom2?");
        when(resultSet.getTimestamp("data_pubblicazione")).thenReturn(tsPubblicazione);
        when(resultSet.getString("tipo_segnalazione")).thenReturn(tipo);
        when(resultSet.getString("stato")).thenReturn("APERTA");

        if ("OGGETTO".equals(tipo)) {
            when(resultSet.getString("categoria")).thenReturn("ELETTRONICA");
            when(resultSet.getString("modalita_consegna")).thenReturn("DROP_POINT");
            when(resultSet.getObject("id_drop_point", Long.class)).thenReturn(77L);
        } else {
            when(resultSet.getString("specie")).thenReturn("Cane");
            when(resultSet.getString("razza")).thenReturn("Labrador");
        }
    }

    @Test
    void testDoSave_OggettoConImmagineEAnimaleSenzaImmagineERollback() throws SQLException {
        PreparedStatement psFiglio = mock(PreparedStatement.class);
        when(connection.prepareStatement(anyString(), anyInt())).thenReturn(preparedStatement);
        when(connection.prepareStatement(anyString())).thenReturn(psFiglio);

        byte[] img = new byte[]{1, 2};
        SegnalazioneOggetto so = new SegnalazioneOggetto();
        so.setIdUtente(1L);
        so.setTitolo("iPhone Perso");
        so.setDescrizione("Nero");
        so.setDataRitrovamento(tsRitrovamento);
        so.setLuogoRitrovamento("Via Roma");
        so.setCitta("Salerno");
        so.setProvincia("SA");
        so.setLatitudine(40.5);
        so.setLongitudine(14.5);
        so.setImmagine(img);
        so.setImmagineContentType("image/png");
        so.setDomandaVerifica1("Colore?");
        so.setDomandaVerifica2("Cover?");
        so.setStato(StatoSegnalazione.APERTA);
        so.setTipoSegnalazione(TipoSegnalazione.OGGETTO);
        so.setCategoria(CategoriaOggetto.ELETTRONICA);
        so.setModalitaConsegna(ModalitaConsegna.DROP_POINT);
        so.setIdDropPoint(9L);

        when(preparedStatement.executeUpdate()).thenReturn(1);
        when(preparedStatement.getGeneratedKeys()).thenReturn(generatedKeys);
        when(generatedKeys.next()).thenReturn(true);
        when(generatedKeys.getLong(1)).thenReturn(50L);

        assertTrue(dao.doSave(so));
        assertEquals(50L, so.getId());
        verify(connection).setAutoCommit(false);
        verify(preparedStatement).setLong(1, 1L);
        verify(preparedStatement).setString(2, "iPhone Perso");
        verify(preparedStatement).setString(3, "Nero");
        verify(preparedStatement).setTimestamp(4, tsRitrovamento);
        verify(preparedStatement).setString(5, "Via Roma");
        verify(preparedStatement).setString(6, "Salerno");
        verify(preparedStatement).setString(7, "SA");
        verify(preparedStatement).setObject(8, 40.5);
        verify(preparedStatement).setObject(9, 14.5);
        verify(preparedStatement).setBytes(10, img);
        verify(preparedStatement).setString(11, "image/png");
        verify(preparedStatement).setString(12, "Colore?");
        verify(preparedStatement).setString(13, "Cover?");
        verify(preparedStatement).setString(14, "APERTA");
        verify(preparedStatement).setString(15, "OGGETTO");
        verify(psFiglio).setLong(1, 50L);
        verify(psFiglio).setString(2, "ELETTRONICA");
        verify(psFiglio).setString(3, "DROP_POINT");
        verify(psFiglio).setObject(4, 9L);
        verify(psFiglio).executeUpdate();
        verify(connection).commit();

        // Animale senza immagine
        clearInvocations(preparedStatement, psFiglio, connection);
        SegnalazioneAnimale sa = new SegnalazioneAnimale();
        sa.setIdUtente(2L);
        sa.setSpecie("Gatto");
        sa.setRazza("Persiano");
        sa.setStato(StatoSegnalazione.APERTA);
        sa.setTipoSegnalazione(TipoSegnalazione.ANIMALE);
        when(preparedStatement.executeUpdate()).thenReturn(1);
        when(generatedKeys.next()).thenReturn(true);
        when(generatedKeys.getLong(1)).thenReturn(51L);

        assertTrue(dao.doSave(sa));
        verify(preparedStatement).setNull(10, Types.BLOB);
        verify(preparedStatement).setNull(11, Types.VARCHAR);
        verify(psFiglio).setLong(1, 51L);
        verify(psFiglio).setString(2, "Gatto");
        verify(psFiglio).setString(3, "Persiano");
        verify(connection).commit();

        // Rollback e SQLException
        when(preparedStatement.executeUpdate()).thenReturn(0);
        assertFalse(dao.doSave(so));
        verify(connection).rollback();

        when(preparedStatement.executeUpdate()).thenThrow(new SQLException("Insert ko"));
        assertFalse(dao.doSave(so));
    }

    @Test
    void testUpdateStatoEDoDelete() throws SQLException {
        when(preparedStatement.executeUpdate()).thenReturn(1, 0);
        assertTrue(dao.updateStato(100L, StatoSegnalazione.CHIUSA));
        verify(preparedStatement).setString(1, "CHIUSA");
        verify(preparedStatement).setLong(2, 100L);
        assertFalse(dao.updateStato(100L, StatoSegnalazione.CHIUSA));

        when(preparedStatement.executeUpdate()).thenReturn(1, 1, 1, 1, 0, 0, 0, 0);
        assertTrue(dao.doDelete(100L));
        verify(connection).commit();
        assertFalse(dao.doDelete(100L));

        when(preparedStatement.executeUpdate()).thenThrow(new SQLException("Del ko"));
        assertFalse(dao.updateStato(100L, StatoSegnalazione.CHIUSA));
        assertFalse(dao.doDelete(100L));
    }

    @Test
    void testDoRetrieveByIdOggetto() throws SQLException {
        setupResultSet("OGGETTO", new byte[]{1, 2, 3});
        SegnalazioneOggetto so = (SegnalazioneOggetto) dao.doRetrieveById(100L);
        verify(preparedStatement).setLong(1, 100L);
        assertNotNull(so);
        assertEquals(100L, so.getId());
        assertEquals(1L, so.getIdUtente());
        assertEquals("Titolo Test", so.getTitolo());
        assertEquals("Desc Test", so.getDescrizione());
        assertEquals(tsRitrovamento, so.getDataRitrovamento());
        assertEquals("Piazza Corso", so.getLuogoRitrovamento());
        assertEquals("Salerno", so.getCitta());
        assertEquals("SA", so.getProvincia());
        assertEquals(40.68, so.getLatitudine());
        assertEquals(14.76, so.getLongitudine());
        assertArrayEquals(new byte[]{1, 2, 3}, so.getImmagine());
        assertEquals("image/png", so.getImmagineContentType());
        assertEquals("Dom1?", so.getDomandaVerifica1());
        assertEquals("Dom2?", so.getDomandaVerifica2());
        assertEquals(tsPubblicazione, so.getDataPubblicazione());
        assertEquals(StatoSegnalazione.APERTA, so.getStato());
        assertEquals(TipoSegnalazione.OGGETTO, so.getTipoSegnalazione());
        assertEquals(CategoriaOggetto.ELETTRONICA, so.getCategoria());
        assertEquals(ModalitaConsegna.DROP_POINT, so.getModalitaConsegna());
        assertEquals(77L, so.getIdDropPoint());
    }

    @Test
    void testDoRetrieveByIdAnimaleSenzaImmagine() throws SQLException {
        setupResultSet("ANIMALE", null);
        SegnalazioneAnimale sa = (SegnalazioneAnimale) dao.doRetrieveById(101L);
        assertNotNull(sa);
        assertEquals("Cane", sa.getSpecie());
        assertEquals("Labrador", sa.getRazza());
        assertNull(sa.getImmagine());
    }

    @Test
    void testDoRetrieveLatestUtenteAllENonTrovato() throws SQLException {
        setupResultSet("OGGETTO", null);
        assertEquals(1, dao.doRetrieveLatest(5).size());
        verify(preparedStatement).setInt(1, 5);

        setupResultSet("ANIMALE", null);
        assertEquals(1, dao.doRetrieveByUtente(1L).size());

        setupResultSet("OGGETTO", null);
        assertEquals(1, dao.doRetrieveAll().size());

        when(resultSet.next()).thenReturn(false);
        assertNull(dao.doRetrieveById(999L));

        when(preparedStatement.executeQuery()).thenThrow(new SQLException("Select ko"));
        assertNull(dao.doRetrieveById(999L));
        assertTrue(dao.doRetrieveLatest(5).isEmpty());
        assertTrue(dao.doRetrieveByUtente(1L).isEmpty());
        assertTrue(dao.doRetrieveAll().isEmpty());
    }

    @Test
    void testDoRetrieveByFiltriEMapRowFallback() throws SQLException {
        setupResultSet("OGGETTO", null);
        List<Segnalazione> filtrata = dao.doRetrieveByFiltri("iphone", "oggetto", "elettronica");
        assertEquals(1, filtrata.size());
        verify(preparedStatement).setObject(1, "%iphone%");
        verify(preparedStatement).setObject(2, "%iphone%");
        verify(preparedStatement).setObject(3, "%iphone%");
        verify(preparedStatement).setObject(4, "OGGETTO");
        verify(preparedStatement).setObject(5, "ELETTRONICA");

        setupResultSet("OGGETTO", null);
        assertEquals(1, dao.doRetrieveByFiltri("   ", "   ", "   ").size());

        setupResultSet("OGGETTO", null);
        assertEquals(1, dao.doRetrieveByFiltri(null, null, null).size());

        // Valori enum non validi o nulli in mapRow
        setupResultSet("OGGETTO", null);
        when(resultSet.getString("categoria")).thenReturn("NON_ESISTE");
        when(resultSet.getString("stato")).thenReturn("STATO_INVALIDO");
        SegnalazioneOggetto fallback = (SegnalazioneOggetto) dao.doRetrieveById(100L);
        assertNotNull(fallback);
        assertNull(fallback.getCategoria());

        when(preparedStatement.executeQuery()).thenThrow(new SQLException("Filter ko"));
        assertTrue(dao.doRetrieveByFiltri("a", "b", "c").isEmpty());
    }
}
