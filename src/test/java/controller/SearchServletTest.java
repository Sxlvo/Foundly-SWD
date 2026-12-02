package controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.bean.Segnalazione;
import model.bean.SegnalazioneOggetto;
import model.service.SegnalazioneService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;

import java.io.IOException;
import java.lang.reflect.Field;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SearchServletTest {

    private SearchServlet servlet;
    private AutoCloseable mocks;

    @Mock private SegnalazioneService service;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private RequestDispatcher dispatcher;

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        servlet = new SearchServlet();
        Field field = SearchServlet.class.getDeclaredField("service");
        field.setAccessible(true);
        field.set(servlet, service);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void testDoGet_RicercaEInoltroAdIndex() throws ServletException, IOException {
        List<Segnalazione> risultati = List.of(new SegnalazioneOggetto());
        when(request.getParameter("q")).thenReturn("chiavi");
        when(request.getParameter("tipo")).thenReturn("OGGETTO");
        when(request.getParameter("categoria")).thenReturn("ALTRO");
        when(service.cercaSegnalazioni("chiavi", "OGGETTO", "ALTRO")).thenReturn(risultati);
        when(request.getRequestDispatcher("/index")).thenReturn(dispatcher);

        servlet.doGet(request, response);

        verify(request).setAttribute("segnalazioni", risultati);
        verify(request).setAttribute("paramQ", "chiavi");
        verify(request).setAttribute("paramTipo", "OGGETTO");
        verify(request).setAttribute("paramCat", "ALTRO");
        verify(dispatcher).forward(request, response);
    }
}
