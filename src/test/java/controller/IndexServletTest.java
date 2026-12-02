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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class IndexServletTest {

    private IndexServlet servlet;
    private AutoCloseable mocks;

    @Mock private SegnalazioneService service;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private RequestDispatcher dispatcher;

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        servlet = new IndexServlet();
        Field field = IndexServlet.class.getDeclaredField("service");
        field.setAccessible(true);
        field.set(servlet, service);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void testDoGet_CaricaUltimeSegnalazioniSeAssenti() throws ServletException, IOException {
        List<Segnalazione> ultime = List.of(new SegnalazioneOggetto());
        when(request.getAttribute("segnalazioni")).thenReturn(null);
        when(service.getUltimeSegnalazioni()).thenReturn(ultime);
        when(request.getRequestDispatcher("/WEB-INF/jsp/home.jsp")).thenReturn(dispatcher);

        servlet.doGet(request, response);

        verify(request).setAttribute("segnalazioni", ultime);
        verify(dispatcher).forward(request, response);
    }

    @Test
    void testDoGet_NonSovrascriveSegnalazioniDaSearch() throws ServletException, IOException {
        when(request.getAttribute("segnalazioni")).thenReturn(List.of(new SegnalazioneOggetto()));
        when(request.getRequestDispatcher("/WEB-INF/jsp/home.jsp")).thenReturn(dispatcher);

        servlet.doGet(request, response);

        verifyNoInteractions(service);
        verify(request, never()).setAttribute(eq("segnalazioni"), any());
        verify(dispatcher).forward(request, response);
    }
}
