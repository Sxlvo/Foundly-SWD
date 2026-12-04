package controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import model.bean.Segnalazione;
import model.bean.SegnalazioneAnimale;
import model.bean.SegnalazioneOggetto;
import model.bean.Utente;
import model.bean.enums.CategoriaOggetto;
import model.bean.enums.ModalitaConsegna;
import model.bean.enums.StatoSegnalazione;
import model.bean.enums.TipoSegnalazione;
import model.service.DropPointService;
import model.service.SegnalazioneService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CreaSegnalazioneServletTest {

    private CreaSegnalazioneServlet servlet;

    @Mock private DropPointService dropPointService;
    @Mock private SegnalazioneService segnalazioneService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private HttpSession session;
    @Mock private RequestDispatcher dispatcher;
    @Mock private Part filePart;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        servlet = new CreaSegnalazioneServlet();

        injectMock(servlet, "dropPointService", dropPointService);
        injectMock(servlet, "segnalazioneService", segnalazioneService);
        when(request.getContextPath()).thenReturn("/Foundly");
    }

    private void injectMock(Object target, String fieldName, Object mock) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, mock);
    }

    @Test
    void testDoGet_LoggatoENonLoggato() throws ServletException, IOException {
        when(request.getSession(false)).thenReturn(null);
        servlet.doGet(request, response);
        verify(response).sendRedirect("/Foundly/login");

        setupUserSession();
        when(dropPointService.findAllApprovati()).thenReturn(new ArrayList<>());
        when(request.getRequestDispatcher("/WEB-INF/jsp/crea_segnalazione.jsp")).thenReturn(dispatcher);

        servlet.doGet(request, response);

        verify(request).setAttribute(eq("listaDropPoint"), any());
        verify(dispatcher).forward(request, response);
    }

    @Test
    void testDoPost_NonLoggatoECampiInvalidi() throws ServletException, IOException {
        when(request.getSession(false)).thenReturn(null);
        servlet.doPost(request, response);
        verify(response).sendRedirect("/Foundly/login");

        setupUserSession();
        when(request.getRequestDispatcher("/WEB-INF/jsp/crea_segnalazione.jsp")).thenReturn(dispatcher);

        // Campi obbligatori mancanti
        setupCommonParams("OGGETTO");
        when(request.getParameter("titolo")).thenReturn("   ");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "Tutti i campi obbligatori devono essere compilati.");

        // Lunghezza massima superata
        setupCommonParams("OGGETTO");
        when(request.getParameter("titolo")).thenReturn("x".repeat(101));
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "Uno o più campi superano la lunghezza massima consentita.");

        // Provincia non valida
        setupCommonParams("OGGETTO");
        when(request.getParameter("provincia")).thenReturn("SAL");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "La provincia deve essere indicata con due lettere (es. MI).");

        // Formato data errato
        setupCommonParams("OGGETTO");
        when(request.getParameter("dataRitrovamento")).thenReturn("non-una-data");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "Formato data non valido.");

        // Data prima del 2000 e data futura
        setupCommonParams("OGGETTO");
        when(request.getParameter("dataRitrovamento")).thenReturn("1999-12-31");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "La data deve essere compresa tra il 01/01/2000 e la data odierna.");

        setupCommonParams("OGGETTO");
        when(request.getParameter("dataRitrovamento")).thenReturn(LocalDate.now().plusDays(2).toString());
        servlet.doPost(request, response);
        verifyNoInteractions(segnalazioneService);
    }

    @Test
    void testDoPost_ValidazioniDropPointESpecieAnimale() throws ServletException, IOException {
        setupUserSession();
        when(request.getRequestDispatcher("/WEB-INF/jsp/crea_segnalazione.jsp")).thenReturn(dispatcher);

        // Drop-Point senza id selezionato
        setupCommonParams("OGGETTO");
        when(request.getParameter("modalita_consegna")).thenReturn("DROP_POINT");
        when(request.getParameter("idDropPoint")).thenReturn("  ");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "Se scegli la modalità Drop-Point devi selezionare un negozio.");

        // Drop-Point con id non numerico
        setupCommonParams("OGGETTO");
        when(request.getParameter("modalita_consegna")).thenReturn("DROP_POINT");
        when(request.getParameter("idDropPoint")).thenReturn("abc");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "Drop-Point selezionato non valido.");

        // Animale senza specie
        setupCommonParams("ANIMALE");
        when(request.getParameter("specie")).thenReturn("");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "Per una segnalazione di animale la specie è obbligatoria.");

        // Immagine con Content-Type non consentito (anti-XSS)
        setupCommonParams("OGGETTO");
        when(request.getParameter("modalita_consegna")).thenReturn("DIRETTA");
        when(request.getPart("immagine")).thenReturn(filePart);
        when(filePart.getSize()).thenReturn(12L);
        when(filePart.getContentType()).thenReturn("text/html");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "Formato immagine non supportato (usa JPEG, PNG, WebP o GIF).");
        verifyNoInteractions(segnalazioneService);
    }

    @Test
    void testDoPost_SuccessoOggettoConDropPoint() throws ServletException, IOException {
        setupUserSession();
        setupCommonParams("OGGETTO");

        when(request.getParameter("categoria")).thenReturn("ELETTRONICA");
        when(request.getParameter("modalita_consegna")).thenReturn("DROP_POINT");
        when(request.getParameter("idDropPoint")).thenReturn("10");

        byte[] img = new byte[]{1, 2, 3};
        when(request.getPart("immagine")).thenReturn(filePart);
        when(filePart.getSize()).thenReturn(3L);
        when(filePart.getInputStream()).thenReturn(new ByteArrayInputStream(img));
        when(filePart.getContentType()).thenReturn("image/png");

        when(segnalazioneService.creaSegnalazione(any())).thenReturn(true);

        servlet.doPost(request, response);

        ArgumentCaptor<Segnalazione> captor = ArgumentCaptor.forClass(Segnalazione.class);
        verify(segnalazioneService).creaSegnalazione(captor.capture());
        SegnalazioneOggetto so = (SegnalazioneOggetto) captor.getValue();
        assertEquals(1L, so.getIdUtente());
        assertEquals("Test Titolo", so.getTitolo());
        assertEquals("Segnalazione di prova", so.getDescrizione());
        assertEquals("Via Roma", so.getLuogoRitrovamento());
        assertEquals("Salerno", so.getCitta());
        assertEquals("SA", so.getProvincia());
        assertEquals("Di che colore è?", so.getDomandaVerifica1());
        assertEquals("Dove l'hai perso?", so.getDomandaVerifica2());
        assertEquals(StatoSegnalazione.APERTA, so.getStato());
        assertEquals(TipoSegnalazione.OGGETTO, so.getTipoSegnalazione());
        assertEquals(CategoriaOggetto.ELETTRONICA, so.getCategoria());
        assertEquals(ModalitaConsegna.DROP_POINT, so.getModalitaConsegna());
        assertEquals(10L, so.getIdDropPoint());
        assertArrayEquals(img, so.getImmagine());
        assertEquals("image/png", so.getImmagineContentType());
        assertNotNull(so.getDataPubblicazione());
        assertNotNull(so.getDataRitrovamento());
        verify(response).sendRedirect("/Foundly/index?msg=success_segnalazione");
    }

    @Test
    void testDoPost_OggettoConsegnaDirettaCategoriaFallbackESalvataggioFallito() throws ServletException, IOException {
        setupUserSession();
        setupCommonParams("OGGETTO");
        when(request.getParameter("dataRitrovamento")).thenReturn("2024-05-10");
        when(request.getParameter("categoria")).thenReturn("CAT_INESISTENTE");
        when(request.getParameter("modalita_consegna")).thenReturn("DIRETTA");
        when(request.getPart("immagine")).thenThrow(new ServletException("No multipart"));
        when(request.getRequestDispatcher("/WEB-INF/jsp/crea_segnalazione.jsp")).thenReturn(dispatcher);
        when(segnalazioneService.creaSegnalazione(any())).thenReturn(false);

        servlet.doPost(request, response);

        ArgumentCaptor<Segnalazione> captor = ArgumentCaptor.forClass(Segnalazione.class);
        verify(segnalazioneService).creaSegnalazione(captor.capture());
        SegnalazioneOggetto so = (SegnalazioneOggetto) captor.getValue();
        assertEquals(CategoriaOggetto.ALTRO, so.getCategoria());
        assertEquals(ModalitaConsegna.DIRETTA, so.getModalitaConsegna());
        assertNull(so.getIdDropPoint());
        assertNull(so.getImmagine());
        verify(request).setAttribute("errore", "Errore nel salvataggio. Controlla i dati inseriti.");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void testDoPost_SuccessoAnimale() throws ServletException, IOException {
        setupUserSession();
        setupCommonParams("ANIMALE");
        when(request.getParameter("specie")).thenReturn("Cane");
        when(request.getParameter("razza")).thenReturn("Labrador");
        when(segnalazioneService.creaSegnalazione(any())).thenReturn(true);

        servlet.doPost(request, response);

        ArgumentCaptor<Segnalazione> captor = ArgumentCaptor.forClass(Segnalazione.class);
        verify(segnalazioneService).creaSegnalazione(captor.capture());
        SegnalazioneAnimale sa = (SegnalazioneAnimale) captor.getValue();
        assertEquals(TipoSegnalazione.ANIMALE, sa.getTipoSegnalazione());
        assertEquals("Cane", sa.getSpecie());
        assertEquals("Labrador", sa.getRazza());
        verify(response).sendRedirect("/Foundly/index?msg=success_segnalazione");
    }

    @Test
    void testDoPost_ExceptionGenerale() throws ServletException, IOException {
        setupUserSession();
        setupCommonParams("OGGETTO");
        when(segnalazioneService.creaSegnalazione(any())).thenThrow(new RuntimeException("Simulazione errore generico"));
        when(request.getRequestDispatcher(anyString())).thenReturn(dispatcher);

        servlet.doPost(request, response);

        verify(request).setAttribute(eq("errore"), contains("troppo grande"));
        verify(dispatcher).forward(request, response);
    }

    private void setupUserSession() {
        Utente u = new Utente();
        u.setId(1L);
        when(request.getSession(false)).thenReturn(session);
        when(session.getAttribute("utente")).thenReturn(u);
    }

    private void setupCommonParams(String tipo) {
        when(request.getParameter("tipo_segnalazione")).thenReturn(tipo);
        when(request.getParameter("titolo")).thenReturn("Test Titolo");
        when(request.getParameter("descrizione")).thenReturn("Segnalazione di prova");
        when(request.getParameter("dataRitrovamento")).thenReturn("2024-01-01T10:00");
        when(request.getParameter("luogo_ritrovamento")).thenReturn("Via Roma");
        when(request.getParameter("citta")).thenReturn("sa");
        when(request.getParameter("provincia")).thenReturn("sa");
        when(request.getParameter("domanda1")).thenReturn("Di che colore è?");
        when(request.getParameter("domanda2")).thenReturn("Dove l'hai perso?");
        when(request.getParameter("citta")).thenReturn("Salerno");
    }
}
