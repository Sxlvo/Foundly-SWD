package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.bean.DropPoint;
import model.service.DropPointService;
import model.utils.ImageContentTypes;

import java.io.IOException;
import java.io.OutputStream;

@WebServlet(name = "DropPointAvatarServlet", value = "/drop-point-avatar")
public class DropPointAvatarServlet extends HttpServlet {

    private final DropPointService dropPointService = new DropPointService();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response) throws ServletException, IOException {

        String idParam = request.getParameter("dpId");
        if (idParam == null) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        long id;
        try {
            id = Long.parseLong(idParam);
        } catch (NumberFormatException ex) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        DropPoint dp = dropPointService.trovaPerId(id);
        if (dp == null || dp.getImmagine() == null || dp.getImmagine().length == 0) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String contentType = ImageContentTypes.normalizeOrDefault(
                dp.getImmagineContentType(), "image/png");

        byte[] img = dp.getImmagine();
        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setContentType(contentType);
        response.setContentLength(img.length);
        try (OutputStream os = response.getOutputStream()) {
            os.write(img);
        }
    }
}
