package controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.bean.DropPoint;
import model.service.DropPointService;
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

class DropPointServletTest {

    private DropPointServlet servlet;
    private AutoCloseable mocks;

    @Mock private DropPointService dropPointService;
    @Mock private HttpServletRequest request;
    @Mock private HttpServletResponse response;
    @Mock private RequestDispatcher dispatcher;

    @BeforeEach
    void setUp() throws Exception {
        mocks = MockitoAnnotations.openMocks(this);
        servlet = new DropPointServlet();
        Field field = DropPointServlet.class.getDeclaredField("dropPointService");
        field.setAccessible(true);
        field.set(servlet, dropPointService);
    }

    @AfterEach
    void tearDown() throws Exception {
        mocks.close();
    }

    @Test
    void testDoGet_CaricaDropPointApprovatiEForward() throws ServletException, IOException {
        List<DropPoint> approvati = List.of(new DropPoint());
        when(dropPointService.findAllApprovati()).thenReturn(approvati);
        when(request.getRequestDispatcher("/WEB-INF/jsp/drop_point.jsp")).thenReturn(dispatcher);

        servlet.doGet(request, response);

        verify(request).setAttribute("dropPoints", approvati);
        verify(dispatcher).forward(request, response);
    }
}
