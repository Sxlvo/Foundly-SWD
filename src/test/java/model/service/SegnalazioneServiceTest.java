package model.service;

import model.bean.Reclamo;
import model.bean.Segnalazione;
import model.bean.SegnalazioneOggetto;
import model.bean.Utente;
import model.bean.enums.StatoSegnalazione;
import model.dao.ReclamoDAO;
import model.dao.SegnalazioneDAO;
import model.utils.GeocodingUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class SegnalazioneServiceTest {

    private SegnalazioneService service;
    private AutoCloseable mocks;

    @Mock private SegnalazioneDAO segnalazioneDAO;
    @Mock private ReclamoDAO reclamoDAO;
    @Mock private UtenteService utenteService;

    private MockedStatic<GeocodingUtils> geoUtilsMock;

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        geoUtilsMock = mockStatic(GeocodingUtils.class);

        service = new SegnalazioneService();
        injectMock(service, "segnalazioneDAO", segnalazioneDAO);
        injectMock(service, "reclamoDAO", reclamoDAO);
        injectMock(service, "utenteService", utenteService);
    }

    private void injectMock(Object target, String fieldName, Object mock) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, mock);
    }

    @AfterEach
    void tearDown() throws Exception {
        geoUtilsMock.close();
        mocks.close();
    }

    @Test
    void testCreaSegnalazione_ConESenzaGeocoding() {
        SegnalazioneOggetto s = new SegnalazioneOggetto();
        s.setLuogoRitrovamento("Via Roma");
        s.setCitta("Salerno");
        s.setProvincia("SA");

        geoUtilsMock.when(() -> GeocodingUtils.getCoordinates("Via Roma", "Salerno", "SA"))
                .thenReturn(new double[]{40.5, 14.5});
        when(segnalazioneDAO.doSave(s)).thenReturn(true, false);

        assertTrue(service.creaSegnalazione(s));
        assertEquals(40.5, s.getLatitudine());
        assertEquals(14.5, s.getLongitudine());
        assertFalse(service.creaSegnalazione(s));

        // Senza luogo o città non chiama GeocodingUtils
        geoUtilsMock.clearInvocations();
        SegnalazioneOggetto senzaIndirizzo = new SegnalazioneOggetto();
        senzaIndirizzo.setLuogoRitrovamento("");
        senzaIndirizzo.setCitta(null);
        when(segnalazioneDAO.doSave(senzaIndirizzo)).thenReturn(true);

        assertTrue(service.creaSegnalazione(senzaIndirizzo));
        geoUtilsMock.verifyNoInteractions();
    }

    @Test
    void testGestisciConfermaScambio_CompletoEIncompleto() {
        long idReclamo = 5L;
        long idSegnalazione = 50L;
        long idFinder = 99L;

        Reclamo r = new Reclamo();
        r.setId(idReclamo);
        r.setIdSegnalazione(idSegnalazione);
        r.setConfermaFinder(true);
        r.setConfermaOwner(true);
        when(reclamoDAO.doRetrieveById(idReclamo)).thenReturn(r);

        SegnalazioneOggetto s = new SegnalazioneOggetto();
        s.setIdUtente(idFinder);
        when(segnalazioneDAO.doRetrieveById(idSegnalazione)).thenReturn(s);

        Utente finder = new Utente();
        finder.setId(idFinder);
        when(utenteService.trovaPerId(idFinder)).thenReturn(finder);

        assertTrue(service.gestisciConfermaScambio(idReclamo, true));
        verify(reclamoDAO).confermaFinder(idReclamo);
        verify(segnalazioneDAO).updateStato(idSegnalazione, StatoSegnalazione.CHIUSA);
        verify(utenteService).aggiornaPunteggioEBadge(eq(finder), eq(1));

        // Ramo owner + scambio non ancora completato
        Reclamo parziale = new Reclamo();
        parziale.setConfermaFinder(false);
        parziale.setConfermaOwner(true);
        when(reclamoDAO.doRetrieveById(6L)).thenReturn(parziale);

        assertFalse(service.gestisciConfermaScambio(6L, false));
        verify(reclamoDAO).confermaOwner(6L);

        when(reclamoDAO.doRetrieveById(7L)).thenReturn(null);
        assertFalse(service.gestisciConfermaScambio(7L, true));
    }

    @Test
    void testAccettaReclamoEChiudi_EMetodiDelegati() {
        when(reclamoDAO.accettaReclamo(1L, "CODE")).thenReturn(false, true, true);
        when(segnalazioneDAO.updateStato(2L, StatoSegnalazione.IN_CONSEGNA)).thenReturn(true, false);

        assertFalse(service.accettaReclamoEChiudiSegnalazione(1L, 2L, "CODE"));
        assertTrue(service.accettaReclamoEChiudiSegnalazione(1L, 2L, "CODE"));
        assertFalse(service.accettaReclamoEChiudiSegnalazione(1L, 2L, "CODE"));

        Segnalazione sample = new SegnalazioneOggetto();
        Reclamo reclamo = new Reclamo();
        when(segnalazioneDAO.doRetrieveLatest(8)).thenReturn(List.of(sample));
        when(segnalazioneDAO.doRetrieveById(10L)).thenReturn(sample);
        when(segnalazioneDAO.doRetrieveByUtente(3L)).thenReturn(List.of(sample));
        when(segnalazioneDAO.doDelete(10L)).thenReturn(true, false);
        when(reclamoDAO.rifiutaReclamo(4L)).thenReturn(true, false);
        when(segnalazioneDAO.doRetrieveByFiltri("chiavi", "OGGETTO", "ALTRO")).thenReturn(List.of(sample));
        when(reclamoDAO.doRetrieveByRichiedente(3L)).thenReturn(List.of(reclamo));
        when(segnalazioneDAO.doRetrieveAll()).thenReturn(List.of(sample));

        assertEquals(1, service.getUltimeSegnalazioni().size());
        assertSame(sample, service.trovaPerId(10L));
        assertEquals(1, service.trovaPerUtente(3L).size());
        assertTrue(service.eliminaSegnalazione(10L));
        assertFalse(service.eliminaSegnalazione(10L));
        assertTrue(service.rifiutaReclamo(4L));
        assertFalse(service.rifiutaReclamo(4L));
        assertEquals(1, service.cercaSegnalazioni("chiavi", "OGGETTO", "ALTRO").size());
        assertEquals(1, service.trovaReclamiFattiDaUtente(3L).size());
        assertEquals(1, service.trovaTutte().size());
    }
}
