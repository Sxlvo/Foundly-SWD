package model.service;

import model.bean.DropPoint;
import model.bean.Reclamo;
import model.bean.Segnalazione;
import model.bean.Utente;
import model.bean.enums.StatoDropPoint;
import model.bean.enums.StatoSegnalazione;
import model.dao.DropPointDAO;
import model.dao.ReclamoDAO;
import model.dao.SegnalazioneDAO;
import model.utils.PasswordUtils;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.MockitoAnnotations;

import java.lang.reflect.Field;
import java.sql.Timestamp;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class DropPointServiceTest {

    private DropPointService service;
    private AutoCloseable mocks;

    @Mock private DropPointDAO dropPointDAO;
    @Mock private ReclamoDAO reclamoDAO;
    @Mock private SegnalazioneDAO segnalazioneDAO;
    @Mock private UtenteService utenteService;
    @Mock private EmailService emailService;

    private MockedStatic<PasswordUtils> passwordUtilsMock;

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        passwordUtilsMock = mockStatic(PasswordUtils.class);

        service = new DropPointService();
        injectMock(service, "dropPointDAO", dropPointDAO);
        injectMock(service, "reclamoDAO", reclamoDAO);
        injectMock(service, "segnalazioneDAO", segnalazioneDAO);
        injectMock(service, "utenteService", utenteService);
        injectMock(service, "emailService", emailService);
    }

    private void injectMock(Object target, String fieldName, Object mock) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, mock);
    }

    @AfterEach
    void tearDown() throws Exception {
        passwordUtilsMock.close();
        mocks.close();
    }

    @Test
    void testRegistraDropPoint_SuccessoDuplicatoEFallito() {
        when(dropPointDAO.doRetrieveByEmail("bar@email.it")).thenReturn(null);
        when(dropPointDAO.doSave(any(DropPoint.class))).thenReturn(true);
        when(utenteService.getEmailAdmins()).thenReturn(List.of("admin@foundly.it"));
        passwordUtilsMock.when(() -> PasswordUtils.hashPassword("pass")).thenReturn("hashPass");

        boolean res = service.registraDropPoint(
                "Bar Centrale", "bar@email.it", "pass", "Via Roma 1", "Salerno", "SA", "0891234567", "09-18", 40.68, 14.76);

        assertTrue(res);
        ArgumentCaptor<DropPoint> captor = ArgumentCaptor.forClass(DropPoint.class);
        verify(dropPointDAO).doSave(captor.capture());
        DropPoint dp = captor.getValue();
        assertEquals("Bar Centrale", dp.getNomeAttivita());
        assertEquals("bar@email.it", dp.getEmail());
        assertEquals("hashPass", dp.getPasswordHash());
        assertEquals("Via Roma 1", dp.getIndirizzo());
        assertEquals("Salerno", dp.getCitta());
        assertEquals("SA", dp.getProvincia());
        assertEquals("0891234567", dp.getTelefono());
        assertEquals("09-18", dp.getOrariApertura());
        assertEquals(40.68, dp.getLatitudine());
        assertEquals(14.76, dp.getLongitudine());
        assertEquals(StatoDropPoint.IN_ATTESA, dp.getStato());
        assertEquals(0, dp.getRitiriEffettuati());
        assertNull(dp.getImmagine());
        assertNull(dp.getImmagineContentType());
        verify(emailService).inviaNotificaAdminNuovoDropPoint("admin@foundly.it", "Bar Centrale", "Salerno");

        // Caso email già presente
        when(dropPointDAO.doRetrieveByEmail("esiste@email.it")).thenReturn(new DropPoint());
        assertFalse(service.registraDropPoint(
                "Bar", "esiste@email.it", "pass", "Via A", "SA", "SA", "123", "09-18", 10.0, 10.0));

        // Caso salvataggio fallito
        clearInvocations(emailService);
        when(dropPointDAO.doRetrieveByEmail("ko@email.it")).thenReturn(null);
        when(dropPointDAO.doSave(any(DropPoint.class))).thenReturn(false);
        assertFalse(service.registraDropPoint(
                "Bar", "ko@email.it", "pass", "Via A", "SA", "SA", "123", "09-18", 10.0, 10.0));
        verifyNoInteractions(emailService);
    }

    @Test
    void testLogin_TuttiICasi() {
        when(dropPointDAO.doRetrieveByEmail("assente@dp.it")).thenReturn(null);
        assertNull(service.login("assente@dp.it", "pass"));

        DropPoint dp = new DropPoint();
        dp.setId(7L);
        dp.setPasswordHash("hashOk");
        when(dropPointDAO.doRetrieveByEmail("dp@dp.it")).thenReturn(dp);
        passwordUtilsMock.when(() -> PasswordUtils.checkPassword("errata", "hashOk")).thenReturn(false);
        passwordUtilsMock.when(() -> PasswordUtils.checkPassword("giusta", "hashOk")).thenReturn(true);
        when(dropPointDAO.doRetrieveById(7L)).thenReturn(dp);

        assertNull(service.login("dp@dp.it", "errata"));
        assertSame(dp, service.login("dp@dp.it", "giusta"));
    }

    @Test
    void testApprovaERifiutaDropPoint() {
        when(dropPointDAO.updateStato(1L, StatoDropPoint.APPROVATO)).thenReturn(true);
        DropPoint dp = new DropPoint();
        dp.setEmail("dp@test.it");
        dp.setNomeAttivita("Bar");
        when(dropPointDAO.doRetrieveById(1L)).thenReturn(dp);

        assertTrue(service.approvaDropPoint(1L));
        verify(emailService).inviaAccettazioneDropPoint("dp@test.it", "Bar");

        when(dropPointDAO.updateStato(2L, StatoDropPoint.APPROVATO)).thenReturn(false);
        assertFalse(service.approvaDropPoint(2L));

        when(dropPointDAO.updateStato(3L, StatoDropPoint.RIFIUTATO)).thenReturn(true, false);
        assertTrue(service.rifiutaDropPoint(3L));
        assertFalse(service.rifiutaDropPoint(3L));
    }

    @Test
    void testRegistraRitiro_TuttiIRami() {
        when(reclamoDAO.doRetrieveByCodiceAndDropPoint("NONE", 1L)).thenReturn(null);
        assertFalse(service.registraRitiro(1L, "NONE"));

        Reclamo nonDepositato = new Reclamo();
        nonDepositato.setDataDeposito(null);
        when(reclamoDAO.doRetrieveByCodiceAndDropPoint("NO_DEP", 1L)).thenReturn(nonDepositato);
        assertFalse(service.registraRitiro(1L, "NO_DEP"));

        Reclamo giaRitirato = new Reclamo();
        giaRitirato.setDataDeposito(new Timestamp(1000L));
        giaRitirato.setDataRitiro(new Timestamp(2000L));
        when(reclamoDAO.doRetrieveByCodiceAndDropPoint("GIA_RIT", 1L)).thenReturn(giaRitirato);
        assertFalse(service.registraRitiro(1L, "GIA_RIT"));

        Reclamo r = new Reclamo();
        r.setId(10L);
        r.setIdSegnalazione(20L);
        r.setDataDeposito(new Timestamp(1000L));
        r.setDataRitiro(null);
        when(reclamoDAO.doRetrieveByCodiceAndDropPoint("CODE", 1L)).thenReturn(r);

        when(reclamoDAO.marcaRitiro(10L)).thenReturn(false);
        assertFalse(service.registraRitiro(1L, "CODE"));

        when(reclamoDAO.marcaRitiro(10L)).thenReturn(true);
        when(segnalazioneDAO.updateStato(20L, StatoSegnalazione.CHIUSA)).thenReturn(false);
        assertFalse(service.registraRitiro(1L, "CODE"));

        when(segnalazioneDAO.updateStato(20L, StatoSegnalazione.CHIUSA)).thenReturn(true);
        Segnalazione s = mock(Segnalazione.class);
        when(s.getIdUtente()).thenReturn(5L);
        when(segnalazioneDAO.doRetrieveById(20L)).thenReturn(s);
        Utente finder = new Utente();
        finder.setId(5L);
        when(utenteService.trovaPerId(5L)).thenReturn(finder);

        assertTrue(service.registraRitiro(1L, "CODE"));
        verify(utenteService).aggiornaPunteggioEBadge(finder, 1);
    }

    @Test
    void testRegistraDeposito_TuttiIRami() {
        when(reclamoDAO.doRetrieveByCodiceAndDropPoint("NONE", 1L)).thenReturn(null);
        assertFalse(service.registraDeposito(1L, "NONE"));

        Reclamo giaDep = new Reclamo();
        giaDep.setDataDeposito(new Timestamp(1000L));
        when(reclamoDAO.doRetrieveByCodiceAndDropPoint("GIA", 1L)).thenReturn(giaDep);
        assertFalse(service.registraDeposito(1L, "GIA"));

        Reclamo r = new Reclamo();
        r.setId(10L);
        r.setDataDeposito(null);
        when(reclamoDAO.doRetrieveByCodiceAndDropPoint("CODE", 1L)).thenReturn(r);
        when(reclamoDAO.marcaDeposito(10L)).thenReturn(true, false);

        assertTrue(service.registraDeposito(1L, "CODE"));
        assertFalse(service.registraDeposito(1L, "CODE"));
    }

    @Test
    void testMetodiDelegatiECounter() {
        DropPoint dp = new DropPoint();
        dp.setId(4L);

        when(dropPointDAO.doRetrieveById(4L)).thenReturn(dp);
        when(reclamoDAO.countDepositiAttiviByDropPoint(4L)).thenReturn(3);
        when(reclamoDAO.countConsegneCompletateByDropPoint(4L)).thenReturn(8);
        when(dropPointDAO.updateProfilo(dp)).thenReturn(true, false);
        when(dropPointDAO.doDeleteById(4L)).thenReturn(true, false);
        when(dropPointDAO.doRetrieveAllApprovati()).thenReturn(List.of(dp));
        when(dropPointDAO.doRetrieveByStato(StatoDropPoint.IN_ATTESA)).thenReturn(List.of(dp));

        assertSame(dp, service.trovaPerId(4L));
        assertEquals(3, service.countDepositiAttivi(4L));
        assertEquals(8, service.countConsegneCompletate(4L));
        assertTrue(service.aggiornaProfilo(dp));
        assertFalse(service.aggiornaProfilo(dp));
        assertTrue(service.eliminaDropPoint(4L));
        assertFalse(service.eliminaDropPoint(4L));
        assertEquals(1, service.findAllApprovati().size());
        assertEquals(1, service.findAllInAttesa().size());
    }
}
