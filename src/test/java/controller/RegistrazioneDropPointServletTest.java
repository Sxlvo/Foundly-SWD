package controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.service.DropPointService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.lang.reflect.Field;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RegistrazioneDropPointServletTest {

    private RegistrazioneDropPointServlet servlet;

    @Mock private DropPointService dpService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private RequestDispatcher dispatcher;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        servlet = new RegistrazioneDropPointServlet();
        injectMock(servlet, "dpService", dpService);
        when(request.getRequestDispatcher("/WEB-INF/jsp/registrazione_droppoint.jsp")).thenReturn(dispatcher);
    }

    private void injectMock(Object target, String fieldName, Object mock) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, mock);
    }

    @Test
    void testDoGet() throws ServletException, IOException {
        servlet.doGet(request, response);
        verify(request).getRequestDispatcher("/WEB-INF/jsp/registrazione_droppoint.jsp");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void testDoPost_Successo() throws ServletException, IOException {
        setupRequestParams("Bar Centrale", "bar@test.it", "40.5", "14.5");
        when(request.getParameter("provincia")).thenReturn("sa");
        when(dpService.registraDropPoint(
                "Bar Centrale", "bar@test.it", "Password123!", "Via Roma 1", "Salerno", "SA", "1234567890", "09:00-18:00", 40.5, 14.5))
                .thenReturn(true);
        when(request.getContextPath()).thenReturn("/Foundly");

        servlet.doPost(request, response);
        verify(response).sendRedirect("/Foundly/login?dpOk=1");
    }

    @Test
    void testDoPost_EmailDuplicata() throws ServletException, IOException {
        setupRequestParams("Bar Centrale", "bar@test.it", "40.5", "14.5");
        when(dpService.registraDropPoint(anyString(), anyString(), anyString(), anyString(),
                anyString(), anyString(), anyString(), anyString(), anyDouble(), anyDouble()))
                .thenReturn(false);

        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "Email già registrata per un altro Drop-Point.");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void testDoPost_CampiMancantiSingoli() throws ServletException, IOException {
        String[] campi = {"nomeAttivita", "email", "password", "indirizzo", "citta", "provincia", "telefono", "orari", "latitudine", "longitudine"};
        for (String campo : campi) {
            setupRequestParams("Bar", "bar@test.it", "40.5", "14.5");
            when(request.getParameter(campo)).thenReturn(null);
            servlet.doPost(request, response);
        }
        setupRequestParams("Bar", "bar@test.it", "non_num", "14.5");
        servlet.doPost(request, response);

        verify(request, times(campi.length + 1)).setAttribute(eq("errore"), contains("Tutti i campi sono obbligatori"));
        verifyNoInteractions(dpService);
    }

    @Test
    void testDoPost_LunghezzeMassimeSuperate() throws ServletException, IOException {
        setupRequestParams("B".repeat(101), "bar@test.it", "40.5", "14.5");
        servlet.doPost(request, response);

        setupRequestParams("Bar", "a".repeat(95) + "@test.it", "40.5", "14.5");
        servlet.doPost(request, response);

        setupRequestParams("Bar", "bar@test.it", "40.5", "14.5");
        when(request.getParameter("indirizzo")).thenReturn("V".repeat(101));
        servlet.doPost(request, response);

        setupRequestParams("Bar", "bar@test.it", "40.5", "14.5");
        when(request.getParameter("citta")).thenReturn("C".repeat(51));
        servlet.doPost(request, response);

        setupRequestParams("Bar", "bar@test.it", "40.5", "14.5");
        when(request.getParameter("provincia")).thenReturn("SAL");
        servlet.doPost(request, response);

        setupRequestParams("Bar", "bar@test.it", "40.5", "14.5");
        when(request.getParameter("orari")).thenReturn("O".repeat(101));
        servlet.doPost(request, response);

        verify(request, times(6)).setAttribute("errore", "Uno o più campi superano la lunghezza massima consentita.");
        verifyNoInteractions(dpService);
    }

    @Test
    void testDoPost_PasswordEmailTelefonoProvinciaInvalidi() throws ServletException, IOException {
        setupRequestParams("Bar Centrale", "bar@test.it", "40.5", "14.5");
        when(request.getParameter("password")).thenReturn("debole");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "La password non rispetta i requisiti (usa solo @$!%*?&._#-).");

        setupRequestParams("Bar Centrale", "email_invalida", "40.5", "14.5");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "Formato email non valido.");

        setupRequestParams("Bar Centrale", "bar@test.it", "40.5", "14.5");
        when(request.getParameter("telefono")).thenReturn("123");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "Il numero di telefono deve contenere esattamente 10 cifre.");

        setupRequestParams("Bar Centrale", "bar@test.it", "40.5", "14.5");
        when(request.getParameter("provincia")).thenReturn("12");
        servlet.doPost(request, response);
        verify(request).setAttribute("errore", "La provincia deve essere indicata con due lettere (es. MI).");

        verifyNoInteractions(dpService);
    }

    @Test
    void testDoPost_CoordinateFuoriRangeEBordiValidi() throws ServletException, IOException {
        String[][] fuoriRange = {{"-90.1", "0"}, {"90.1", "0"}, {"0", "-180.1"}, {"0", "180.1"}};
        for (String[] c : fuoriRange) {
            setupRequestParams("Bar", "bar@test.it", c[0], c[1]);
            servlet.doPost(request, response);
        }
        verify(request, times(4)).setAttribute("errore", "Coordinate geografiche non valide.");
        verifyNoInteractions(dpService);

        // Bordi esatti validi (-90, 90, -180, 180)
        when(dpService.registraDropPoint(anyString(), anyString(), anyString(), anyString(),
                anyString(), anyString(), anyString(), anyString(), anyDouble(), anyDouble()))
                .thenReturn(true);
        when(request.getContextPath()).thenReturn("/Foundly");

        setupRequestParams("Bar", "bar@test.it", "-90.0", "-180.0");
        servlet.doPost(request, response);
        setupRequestParams("Bar", "bar@test.it", "90.0", "180.0");
        servlet.doPost(request, response);
        verify(response, times(2)).sendRedirect("/Foundly/login?dpOk=1");
    }

    private void setupRequestParams(String nome, String email, String lat, String lon) {
        when(request.getParameter("nomeAttivita")).thenReturn(nome);
        when(request.getParameter("email")).thenReturn(email);
        when(request.getParameter("password")).thenReturn("Password123!");
        when(request.getParameter("latitudine")).thenReturn(lat);
        when(request.getParameter("longitudine")).thenReturn(lon);
        when(request.getParameter("indirizzo")).thenReturn("Via Roma 1");
        when(request.getParameter("citta")).thenReturn("Salerno");
        when(request.getParameter("provincia")).thenReturn("SA");
        when(request.getParameter("telefono")).thenReturn("1234567890");
        when(request.getParameter("orari")).thenReturn("09:00-18:00");
    }
}
