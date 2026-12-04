package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.bean.DropPoint;
import model.bean.Reclamo;
import model.bean.Segnalazione;
import model.bean.SegnalazioneAnimale;
import model.bean.SegnalazioneOggetto;
import model.bean.Utente;
import model.bean.enums.ModalitaConsegna;
import model.bean.enums.StatoSegnalazione;
import model.dao.ReclamoDAO;
import model.service.DropPointService;
import model.service.EmailService;
import model.service.SegnalazioneService;
import model.service.UtenteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class GestioneReclamoServletTest {

    private GestioneReclamoServlet servlet;

    @Mock private ReclamoDAO reclamoDAO;
    @Mock private SegnalazioneService segnalazioneService;
    @Mock private EmailService emailService;
    @Mock private UtenteService utenteService;
    @Mock private DropPointService dropPointService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private HttpSession session;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        servlet = new GestioneReclamoServlet();

        injectMock(servlet, "reclamoDAO", reclamoDAO);
        injectMock(servlet, "segnalazioneService", segnalazioneService);
        injectMock(servlet, "emailService", emailService);
        injectMock(servlet, "utenteService", utenteService);
        injectMock(servlet, "dropPointService", dropPointService);
    }

    private void injectMock(Object target, String fieldName, Object mock) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, mock);
    }

    @Test
    void testDoPost_NoSessionEDropPointSenzaUtente() throws ServletException, IOException {
        when(request.getSession(false)).thenReturn(null);
        servlet.doPost(request, response);
        verify(response).sendRedirect("login");

        // Utente loggato ma tenta conferma_ritiro riservata a DropPoint
        clearInvocations(response);
        setupUtenteSession(1L);
        when(session.getAttribute("dropPoint")).thenReturn(null);
        when(request.getParameter("action")).thenReturn("conferma_ritiro");
        servlet.doPost(request, response);
        verify(response).sendRedirect("login");

        // DropPoint loggato ma tenta azione riservata ad utente
        clearInvocations(response);
        when(session.getAttribute("utente")).thenReturn(null);
        setupDropPointSession();
        when(request.getParameter("action")).thenReturn("invia");
        servlet.doPost(request, response);
        verify(response).sendRedirect("login");
    }

    @Test
    void testDoPost_ConfermaRitiro_SuccessoCodiceErratoEdEccezione() throws ServletException, IOException {
        setupDropPointSession();
        when(request.getParameter("action")).thenReturn("conferma_ritiro");
        when(request.getParameter("idReclamo")).thenReturn("10");
        when(request.getParameter("idSegnalazione")).thenReturn("20");
        when(request.getParameter("codiceConsegna")).thenReturn("ABC123");

        Reclamo reclamo = new Reclamo();
        reclamo.setId(10L);
        reclamo.setIdSegnalazione(20L);
        when(reclamoDAO.doRetrieveByCodiceAndDropPoint("ABC123", 7L)).thenReturn(reclamo);
        when(segnalazioneService.accettaReclamoEChiudiSegnalazione(10L, 20L, "ABC123"))
                .thenReturn(true, false);

        servlet.doPost(request, response);
        verify(response).sendRedirect("area-drop-point?msg=successo_consegna");

        servlet.doPost(request, response);
        verify(response).sendRedirect("area-drop-point?msg=codice_errato");

        when(request.getParameter("idReclamo")).thenReturn("invalid_id");
        servlet.doPost(request, response);
        verify(response).sendRedirect("area-drop-point?err=errore");
    }

    @Test
    void testDoPost_Invia_SegnalazioneChiusaEsistenteESuccessoConMail() throws ServletException, IOException {
        setupUtenteSession(100L);
        when(request.getParameter("action")).thenReturn("invia");
        when(request.getParameter("idSegnalazione")).thenReturn("1");

        // Segnalazione chiusa o nulla
        when(segnalazioneService.trovaPerId(1L)).thenReturn(null);
        servlet.doPost(request, response);
        verify(response).sendRedirect("dettaglio-segnalazione?id=1&msg=segnalazione_chiusa");

        Segnalazione s = new SegnalazioneOggetto();
        s.setIdUtente(50L);
        s.setTitolo("Portafoglio");
        s.setStato(StatoSegnalazione.APERTA);
        when(segnalazioneService.trovaPerId(1L)).thenReturn(s);

        // Reclamo già esistente
        when(reclamoDAO.doRetrieveBySegnalazioneAndUtente(1L, 100L)).thenReturn(new Reclamo());
        servlet.doPost(request, response);
        verify(response).sendRedirect("dettaglio-segnalazione?id=1&msg=reclamo_esistente");

        // Salvataggio riuscito e invio email al finder
        when(reclamoDAO.doRetrieveBySegnalazioneAndUtente(1L, 100L)).thenReturn(null);
        when(request.getParameter("risposta1")).thenReturn("Nero");
        when(request.getParameter("risposta2")).thenReturn("Pelle");
        when(reclamoDAO.doSave(any(Reclamo.class))).thenReturn(true);
        Utente finder = new Utente();
        finder.setEmail("finder@test.it");
        when(utenteService.trovaPerId(50L)).thenReturn(finder);

        servlet.doPost(request, response);

        ArgumentCaptor<Reclamo> captor = ArgumentCaptor.forClass(Reclamo.class);
        verify(reclamoDAO).doSave(captor.capture());
        assertEquals(1L, captor.getValue().getIdSegnalazione());
        assertEquals(100L, captor.getValue().getIdUtenteRichiedente());
        assertEquals("Nero", captor.getValue().getRispostaVerifica1());
        assertEquals("Pelle", captor.getValue().getRispostaVerifica2());
        verify(emailService).inviaNotificaNuovoReclamo("finder@test.it", "Portafoglio", "testuser");
        verify(response, atLeastOnce()).sendRedirect("dettaglio-segnalazione?id=1&msg=reclamo_inviato");
    }

    @Test
    void testDoPost_Accetta_ConsegnaDirettaEDropPoint() throws ServletException, IOException {
        Utente finder = setupUtenteSession(1L);
        finder.setNome("Mario");
        finder.setCognome("Rossi");
        finder.setEmail("mario@test.it");

        when(request.getParameter("action")).thenReturn("accetta");
        when(request.getParameter("idReclamo")).thenReturn("10");
        when(request.getParameter("idSegnalazione")).thenReturn("20");

        // Caso 1: Animale (consegna diretta)
        SegnalazioneAnimale sa = new SegnalazioneAnimale();
        sa.setTitolo("Gatto");
        sa.setIdUtente(1L);
        when(segnalazioneService.trovaPerId(20L)).thenReturn(sa);
        when(reclamoDAO.accettaReclamo(10L, null)).thenReturn(true);

        Reclamo r = new Reclamo();
        r.setIdSegnalazione(20L);
        r.setIdUtenteRichiedente(2L);
        when(reclamoDAO.doRetrieveById(10L)).thenReturn(r);

        Utente owner = new Utente();
        owner.setNome("Luigi");
        owner.setCognome("Verdi");
        owner.setEmail("luigi@test.it");
        when(utenteService.trovaPerId(2L)).thenReturn(owner);

        servlet.doPost(request, response);

        verify(emailService).inviaConfermaAccettazioneFinder("mario@test.it", "Gatto", "Luigi Verdi", null, null);
        verify(emailService).inviaReclamoAccettatoOwner("luigi@test.it", "Gatto", "Mario Rossi", null);
        verify(response).sendRedirect("dettaglio-segnalazione?id=20&msg=scambio_avviato");

        // Caso 2: Oggetto con modalità DROP_POINT
        clearInvocations(emailService, response);
        SegnalazioneOggetto so = new SegnalazioneOggetto();
        so.setIdUtente(1L);
        so.setTitolo("Zaino");
        so.setModalitaConsegna(ModalitaConsegna.DROP_POINT);
        so.setIdDropPoint(7L);
        when(segnalazioneService.trovaPerId(20L)).thenReturn(so);

        DropPoint dp = new DropPoint();
        dp.setNomeAttivita("Bar Centrale");
        when(dropPointService.trovaPerId(7L)).thenReturn(dp);
        when(reclamoDAO.accettaReclamo(eq(10L), anyString())).thenReturn(true);

        servlet.doPost(request, response);

        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).inviaConfermaAccettazioneFinder(
                eq("mario@test.it"), eq("Zaino"), eq("Luigi Verdi"), codeCaptor.capture(), eq("Bar Centrale"));
        assertNotNull(codeCaptor.getValue());
        assertEquals(6, codeCaptor.getValue().length());
        verify(response).sendRedirect("dettaglio-segnalazione?id=20&msg=attesa_ritiro");

        // Caso 3: Utente non proprietario tenta di accettare (IDOR bloccato)
        clearInvocations(response, reclamoDAO);
        so.setIdUtente(999L);
        servlet.doPost(request, response);
        verify(reclamoDAO, never()).accettaReclamo(anyLong(), any());
        verify(response).sendRedirect("index");
    }

    @Test
    void testDoPost_RifiutaEConfermaScambioFinderEOwner() throws ServletException, IOException {
        setupUtenteSession(1L);
        when(request.getParameter("action")).thenReturn("rifiuta");
        when(request.getParameter("idReclamo")).thenReturn("5");
        when(request.getParameter("idSegnalazione")).thenReturn("10");

        Segnalazione segRifiuto = new SegnalazioneOggetto();
        segRifiuto.setIdUtente(1L);
        when(segnalazioneService.trovaPerId(10L)).thenReturn(segRifiuto);
        Reclamo reclamoRifiuto = new Reclamo();
        reclamoRifiuto.setIdSegnalazione(10L);
        when(reclamoDAO.doRetrieveById(5L)).thenReturn(reclamoRifiuto);

        servlet.doPost(request, response);
        verify(segnalazioneService).rifiutaReclamo(5L);
        verify(response).sendRedirect("dettaglio-segnalazione?id=10&msg=reclamo_rifiutato");

        // Rifiuto da non proprietario bloccato
        clearInvocations(response, segnalazioneService);
        segRifiuto.setIdUtente(99L);
        when(segnalazioneService.trovaPerId(10L)).thenReturn(segRifiuto);
        servlet.doPost(request, response);
        verify(segnalazioneService, never()).rifiutaReclamo(anyLong());
        verify(response).sendRedirect("index");

        // Conferma scambio: non ancora finito (owner legittimo)
        when(request.getParameter("action")).thenReturn("conferma_scambio");
        when(request.getParameter("idReclamo")).thenReturn("1");
        when(request.getParameter("idSegnalazione")).thenReturn("2");

        Segnalazione s = new SegnalazioneOggetto();
        s.setIdUtente(99L);
        when(segnalazioneService.trovaPerId(2L)).thenReturn(s);
        Reclamo reclamoOwner = new Reclamo();
        reclamoOwner.setIdSegnalazione(2L);
        reclamoOwner.setIdUtenteRichiedente(1L);
        when(reclamoDAO.doRetrieveById(1L)).thenReturn(reclamoOwner);
        when(segnalazioneService.gestisciConfermaScambio(1L, false)).thenReturn(false);

        servlet.doPost(request, response);
        verify(response).sendRedirect("dettaglio-segnalazione?id=2&msg=conferma_registrata");

        // Conferma scambio da utente estraneo bloccata e ID malformato gestito
        clearInvocations(response);
        reclamoOwner.setIdUtenteRichiedente(777L);
        servlet.doPost(request, response);
        verify(response).sendRedirect("index");

        clearInvocations(response);
        when(request.getParameter("idReclamo")).thenReturn("abc");
        servlet.doPost(request, response);
        verify(response).sendRedirect("index");
        when(request.getParameter("idReclamo")).thenReturn("1");

        // Conferma scambio: completato dal finder (ricarica utente in sessione)
        s.setIdUtente(1L);
        Utente aggiornato = new Utente();
        aggiornato.setId(1L);
        when(segnalazioneService.gestisciConfermaScambio(1L, true)).thenReturn(true);
        when(utenteService.trovaPerId(1L)).thenReturn(aggiornato);

        servlet.doPost(request, response);
        verify(session).setAttribute("utente", aggiornato);
        verify(response).sendRedirect("dettaglio-segnalazione?id=2&msg=scambio_completato");
    }

    @Test
    void testAzioniSuReclamoDiAltraSegnalazioneVengonoRifiutate() throws ServletException, IOException {
        setupUtenteSession(1L);
        when(request.getParameter("idReclamo")).thenReturn("10");
        when(request.getParameter("idSegnalazione")).thenReturn("20");

        Segnalazione segnalazione = new SegnalazioneOggetto();
        segnalazione.setIdUtente(1L);
        when(segnalazioneService.trovaPerId(20L)).thenReturn(segnalazione);

        Reclamo reclamo = new Reclamo();
        reclamo.setIdSegnalazione(21L);
        when(reclamoDAO.doRetrieveById(10L)).thenReturn(reclamo);

        for (String action : new String[]{"accetta", "rifiuta", "conferma_scambio"}) {
            when(request.getParameter("action")).thenReturn(action);
            servlet.doPost(request, response);
        }

        verify(response, times(3)).sendRedirect("index");
        verify(reclamoDAO, never()).accettaReclamo(anyLong(), any());
        verify(segnalazioneService, never()).rifiutaReclamo(anyLong());
        verify(segnalazioneService, never()).gestisciConfermaScambio(anyLong(), anyBoolean());
        verifyNoInteractions(emailService);
    }

    @Test
    void testRitiroRifiutaCodiceDiAltroDropPointOReclamo() throws ServletException, IOException {
        setupDropPointSession();
        when(request.getParameter("action")).thenReturn("conferma_ritiro");
        when(request.getParameter("idReclamo")).thenReturn("10");
        when(request.getParameter("idSegnalazione")).thenReturn("20");
        when(request.getParameter("codiceConsegna")).thenReturn("ABC123");

        servlet.doPost(request, response);

        Reclamo reclamo = new Reclamo();
        reclamo.setId(11L);
        reclamo.setIdSegnalazione(20L);
        when(reclamoDAO.doRetrieveByCodiceAndDropPoint("ABC123", 7L)).thenReturn(reclamo);
        servlet.doPost(request, response);

        reclamo.setId(10L);
        reclamo.setIdSegnalazione(21L);
        servlet.doPost(request, response);

        when(request.getParameter("codiceConsegna")).thenReturn(null, " ", "ABC123");
        servlet.doPost(request, response);
        servlet.doPost(request, response);
        when(session.getAttribute("dropPoint")).thenReturn(new DropPoint());
        servlet.doPost(request, response);

        verify(response, times(6)).sendRedirect("area-drop-point?msg=codice_errato");
        verify(reclamoDAO, times(3)).doRetrieveByCodiceAndDropPoint("ABC123", 7L);
        verifyNoInteractions(segnalazioneService);
    }

    private Utente setupUtenteSession(long id) {
        Utente u = new Utente();
        u.setId(id);
        u.setUsername("testuser");
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("utente")).thenReturn(u);
        return u;
    }

    private void setupDropPointSession() {
        DropPoint dp = new DropPoint();
        dp.setId(7L);
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("dropPoint")).thenReturn(dp);
    }
}
