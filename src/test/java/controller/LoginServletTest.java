package controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.bean.DropPoint;
import model.bean.Utente;
import model.service.DropPointService;
import model.service.UtenteService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.lang.reflect.Field;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class LoginServletTest {

    private LoginServlet servlet;

    @Mock private UtenteService utenteService;
    @Mock private DropPointService dropPointService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private HttpSession session;
    @Mock private RequestDispatcher dispatcher;

    @BeforeEach
    void setUp() throws Exception {
        MockitoAnnotations.openMocks(this);
        servlet = new LoginServlet();
        injectMock(servlet, "utenteService", utenteService);
        injectMock(servlet, "dropPointService", dropPointService);
        when(request.getSession(true)).thenReturn(session);
        when(request.getContextPath()).thenReturn("/Foundly");
    }

    private void injectMock(Object target, String fieldName, Object mock) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, mock);
    }

    @Test
    void testLoginUtenteSuccess() throws ServletException, IOException {
        when(request.getParameter("email")).thenReturn("mario@test.it");
        when(request.getParameter("password")).thenReturn("password123");

        Utente utenteFinto = new Utente();
        utenteFinto.setEmail("mario@test.it");
        when(utenteService.login("mario@test.it", "password123")).thenReturn(utenteFinto);

        servlet.doPost(request, response);

        verify(session).removeAttribute("dropPoint");
        verify(request).changeSessionId();
        verify(session).setAttribute("utente", utenteFinto);
        verify(session).setAttribute("ruoloLoggato", "CITTADINO");
        verify(session).setMaxInactiveInterval(30 * 60);
        verify(response).sendRedirect("/Foundly/index");
    }

    @Test
    void testLoginDropPointSuccess() throws ServletException, IOException {
        when(request.getParameter("email")).thenReturn("dp@foundly.it");
        when(request.getParameter("password")).thenReturn("dpPass");

        when(utenteService.login(anyString(), anyString())).thenReturn(null);
        DropPoint dpFinto = new DropPoint();
        when(dropPointService.login("dp@foundly.it", "dpPass")).thenReturn(dpFinto);

        servlet.doPost(request, response);

        verify(session).removeAttribute("utente");
        verify(request).changeSessionId();
        verify(session).setAttribute("dropPoint", dpFinto);
        verify(session).setAttribute("ruoloLoggato", "DROPPOINT");
        verify(session).setMaxInactiveInterval(30 * 60);
        verify(response).sendRedirect("/Foundly/area-drop-point");
    }

    @Test
    void testLoginFailure() throws ServletException, IOException {
        when(request.getParameter("email")).thenReturn("errato@test.it");
        when(request.getParameter("password")).thenReturn("errato");

        when(utenteService.login(anyString(), anyString())).thenReturn(null);
        when(dropPointService.login(anyString(), anyString())).thenReturn(null);
        when(request.getRequestDispatcher("/WEB-INF/jsp/login.jsp")).thenReturn(dispatcher);

        servlet.doPost(request, response);

        verify(request).setAttribute("errore", "Email o Password non validi.");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void testDoGet() throws ServletException, IOException {
        when(request.getRequestDispatcher("/WEB-INF/jsp/login.jsp")).thenReturn(dispatcher);

        servlet.doGet(request, response);

        verify(dispatcher).forward(request, response);
    }
}
