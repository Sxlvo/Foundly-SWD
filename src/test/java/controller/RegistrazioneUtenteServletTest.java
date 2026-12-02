package controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletConfig;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.service.UtenteService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RegistrazioneUtenteServletTest {

    private static final String JSP_REGISTRAZIONE = "/WEB-INF/jsp/registrazione_utente.jsp";

    private RegistrazioneUtenteServlet servlet;
    private AutoCloseable mocks;

    @Mock private UtenteService utenteService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private RequestDispatcher dispatcher;
    @Mock private ServletConfig servletConfig;
    @Mock private ServletContext servletContext;

    @BeforeEach
    void setUp() throws ServletException {
        mocks = MockitoAnnotations.openMocks(this);

        when(servletConfig.getServletContext()).thenReturn(servletContext);
        when(servletConfig.getServletName()).thenReturn("RegistrazioneUtenteServlet");

        servlet = new RegistrazioneUtenteServlet(utenteService);
        servlet.init(servletConfig);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void testDoGet_MostraFormRegistrazione() throws ServletException, IOException {
        RegistrazioneUtenteServlet defaultServlet = new RegistrazioneUtenteServlet();
        when(request.getRequestDispatcher(JSP_REGISTRAZIONE)).thenReturn(dispatcher);

        defaultServlet.doGet(request, response);

        verify(request).getRequestDispatcher(JSP_REGISTRAZIONE);
        verify(dispatcher).forward(request, response);
        verifyNoInteractions(utenteService);
    }

    @Test
    void testDoPost_RegistrazioneRiuscita() throws ServletException, IOException, SQLException {
        setupParametriValidi();
        // Verifica anche il trim sugli input testuali senza toccare la password
        when(request.getParameter("nome")).thenReturn("  Mario  ");
        when(request.getParameter("email")).thenReturn("  mario.rossi@test.it  ");
        when(request.getContextPath()).thenReturn("/Foundly");

        when(utenteService.registraUtente(
                "Mario", "Rossi", "mario99", "mario.rossi@test.it", "PassSicura1!", "3331234567"))
                .thenReturn(true);

        servlet.doPost(request, response);

        verify(utenteService).registraUtente(
                "Mario", "Rossi", "mario99", "mario.rossi@test.it", "PassSicura1!", "3331234567");

        ArgumentCaptor<String> redirectCaptor = ArgumentCaptor.forClass(String.class);
        verify(response).sendRedirect(redirectCaptor.capture());
        assertEquals("/Foundly/login?regOk=1", redirectCaptor.getValue());

        verify(request, never()).getRequestDispatcher(anyString());
    }

    @Test
    void testDoPost_EmailOUsernameEsistenti() throws ServletException, IOException, SQLException {
        setupParametriValidi();
        when(request.getRequestDispatcher(JSP_REGISTRAZIONE)).thenReturn(dispatcher);
        when(utenteService.registraUtente(
                "Mario", "Rossi", "mario99", "mario.rossi@test.it", "PassSicura1!", "3331234567"))
                .thenReturn(false);

        servlet.doPost(request, response);

        ArgumentCaptor<Integer> statusCaptor = ArgumentCaptor.forClass(Integer.class);
        verify(response).setStatus(statusCaptor.capture());
        assertEquals(HttpServletResponse.SC_CONFLICT, statusCaptor.getValue());

        ArgumentCaptor<Object> erroreCaptor = ArgumentCaptor.forClass(Object.class);
        verify(request).setAttribute(eq("errore"), erroreCaptor.capture());
        assertEquals("Email o Username già esistenti.", erroreCaptor.getValue());

        verify(dispatcher).forward(request, response);
        verify(response, never()).sendRedirect(anyString());
    }

    @Test
    void testDoPost_DatabaseNonDisponibile() throws ServletException, IOException, SQLException {
        setupParametriValidi();
        when(request.getRequestDispatcher(JSP_REGISTRAZIONE)).thenReturn(dispatcher);
        when(utenteService.registraUtente(
                "Mario", "Rossi", "mario99", "mario.rossi@test.it", "PassSicura1!", "3331234567"))
                .thenThrow(new SQLException("Connection refused", "08S01", 0));

        servlet.doPost(request, response);

        ArgumentCaptor<Integer> statusCaptor = ArgumentCaptor.forClass(Integer.class);
        verify(response).setStatus(statusCaptor.capture());
        assertEquals(HttpServletResponse.SC_SERVICE_UNAVAILABLE, statusCaptor.getValue());

        ArgumentCaptor<Object> erroreCaptor = ArgumentCaptor.forClass(Object.class);
        verify(request).setAttribute(eq("errore"), erroreCaptor.capture());
        assertEquals("Registrazione non disponibile. Riprova tra poco.", erroreCaptor.getValue());

        verify(servletContext).log(contains("SQLState=08S01"));
        verify(dispatcher).forward(request, response);
        verify(response, never()).sendRedirect(anyString());
    }

    @Test
    void testDoPost_CampoObbligatorioMancante() throws ServletException, IOException {
        when(request.getRequestDispatcher(JSP_REGISTRAZIONE)).thenReturn(dispatcher);
        String[] campi = {"nome", "cognome", "username", "email", "password", "telefono"};
        for (String campo : campi) {
            setupParametriValidi();
            when(request.getParameter(campo)).thenReturn(null);
            servlet.doPost(request, response);
        }
        setupParametriValidi();
        when(request.getParameter("nome")).thenReturn("   ");
        servlet.doPost(request, response);

        ArgumentCaptor<Object> erroreCaptor = ArgumentCaptor.forClass(Object.class);
        verify(request, org.mockito.Mockito.times(campi.length + 1)).setAttribute(eq("errore"), erroreCaptor.capture());
        assertEquals("Tutti i campi sono obbligatori.", erroreCaptor.getValue());

        verify(dispatcher, org.mockito.Mockito.times(campi.length + 1)).forward(request, response);
        verifyNoInteractions(utenteService);
    }

    @Test
    void testDoPost_CampoOltreLunghezzaMassima() throws ServletException, IOException, SQLException {
        when(request.getRequestDispatcher(JSP_REGISTRAZIONE)).thenReturn(dispatcher);

        setupParametriValidi();
        when(request.getParameter("nome")).thenReturn("n".repeat(51));
        servlet.doPost(request, response);

        setupParametriValidi();
        when(request.getParameter("cognome")).thenReturn("c".repeat(51));
        servlet.doPost(request, response);

        setupParametriValidi();
        when(request.getParameter("username")).thenReturn("u".repeat(31));
        servlet.doPost(request, response);

        setupParametriValidi();
        when(request.getParameter("email")).thenReturn("e".repeat(96) + "@a.it");
        servlet.doPost(request, response);

        ArgumentCaptor<Object> erroreCaptor = ArgumentCaptor.forClass(Object.class);
        verify(request, org.mockito.Mockito.times(4)).setAttribute(eq("errore"), erroreCaptor.capture());
        assertEquals("Uno o più campi superano la lunghezza massima consentita.", erroreCaptor.getValue());

        verify(dispatcher, org.mockito.Mockito.times(4)).forward(request, response);
        verifyNoInteractions(utenteService);
    }

    @Test
    void testDoPost_LimitiLunghezzaEsattiConsentiti() throws ServletException, IOException, SQLException {
        setupParametriValidi();
        String nome50 = "n".repeat(50);
        String cognome50 = "c".repeat(50);
        String user30 = "u".repeat(30);
        String email100 = "e".repeat(92) + "@test.it";
        when(request.getParameter("nome")).thenReturn(nome50);
        when(request.getParameter("cognome")).thenReturn(cognome50);
        when(request.getParameter("username")).thenReturn(user30);
        when(request.getParameter("email")).thenReturn(email100);
        when(request.getContextPath()).thenReturn("/Foundly");
        when(utenteService.registraUtente(nome50, cognome50, user30, email100, "PassSicura1!", "3331234567"))
                .thenReturn(true);

        servlet.doPost(request, response);
        verify(response).sendRedirect("/Foundly/login?regOk=1");
    }

    @Test
    void testDoPost_PasswordNonValida() throws ServletException, IOException {
        setupParametriValidi();
        when(request.getParameter("password")).thenReturn("debole123");
        when(request.getRequestDispatcher(JSP_REGISTRAZIONE)).thenReturn(dispatcher);

        servlet.doPost(request, response);

        ArgumentCaptor<Object> erroreCaptor = ArgumentCaptor.forClass(Object.class);
        verify(request).setAttribute(eq("errore"), erroreCaptor.capture());
        assertEquals("La password non rispetta i requisiti (usa solo @$!%*?&._#-).", erroreCaptor.getValue());

        verify(dispatcher).forward(request, response);
        verifyNoInteractions(utenteService);
    }

    @Test
    void testDoPost_EmailMalformata() throws ServletException, IOException {
        setupParametriValidi();
        when(request.getParameter("email")).thenReturn("mario.rossi.it");
        when(request.getRequestDispatcher(JSP_REGISTRAZIONE)).thenReturn(dispatcher);

        servlet.doPost(request, response);

        ArgumentCaptor<Object> erroreCaptor = ArgumentCaptor.forClass(Object.class);
        verify(request).setAttribute(eq("errore"), erroreCaptor.capture());
        assertEquals("Formato email non valido.", erroreCaptor.getValue());

        verify(dispatcher).forward(request, response);
        verifyNoInteractions(utenteService);
    }

    @Test
    void testDoPost_TelefonoNonValido() throws ServletException, IOException {
        setupParametriValidi();
        when(request.getParameter("telefono")).thenReturn("12345");
        when(request.getRequestDispatcher(JSP_REGISTRAZIONE)).thenReturn(dispatcher);

        servlet.doPost(request, response);

        ArgumentCaptor<Object> erroreCaptor = ArgumentCaptor.forClass(Object.class);
        verify(request).setAttribute(eq("errore"), erroreCaptor.capture());
        assertEquals("Il numero di telefono deve contenere esattamente 10 cifre.", erroreCaptor.getValue());

        verify(dispatcher).forward(request, response);
        verifyNoInteractions(utenteService);
    }

    private void setupParametriValidi() {
        when(request.getParameter("nome")).thenReturn("Mario");
        when(request.getParameter("cognome")).thenReturn("Rossi");
        when(request.getParameter("username")).thenReturn("mario99");
        when(request.getParameter("email")).thenReturn("mario.rossi@test.it");
        when(request.getParameter("password")).thenReturn("PassSicura1!");
        when(request.getParameter("telefono")).thenReturn("3331234567");
    }
}
