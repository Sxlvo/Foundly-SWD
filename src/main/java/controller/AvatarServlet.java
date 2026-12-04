package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.bean.Utente;
import model.service.UtenteService;
import model.utils.ImageContentTypes;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

@WebServlet(name = "AvatarServlet", value = "/avatar")
public class AvatarServlet extends HttpServlet {

    private final UtenteService utenteService = new UtenteService();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response) throws IOException {

        String idParam = request.getParameter("userId");
        long userId;

        try {
            userId = Long.parseLong(idParam);
        } catch (Exception e) {
            sendDefaultAvatar(response);
            return;
        }

        Utente u = utenteService.trovaPerId(userId);
        if (u == null || u.getImmagineProfilo() == null || u.getImmagineProfilo().length == 0) {
            sendDefaultAvatar(response);
            return;
        }

        String contentType = ImageContentTypes.normalizeOrDefault(
                u.getImmagineProfiloContentType(), "image/jpeg");

        byte[] data = u.getImmagineProfilo();

        response.setHeader("X-Content-Type-Options", "nosniff");
        response.setContentType(contentType);
        response.setContentLength(data.length);

        try (OutputStream os = response.getOutputStream()) {
            os.write(data);
        }
    }

    private void sendDefaultAvatar(HttpServletResponse response) throws IOException {
        try (InputStream is = getServletContext()
                .getResourceAsStream("/assets/images/default-avatar.png")) {

            if (is == null) {
                response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                return;
            }

            byte[] buffer = is.readAllBytes();

            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setContentType("image/png");
            response.setContentLength(buffer.length);

            try (OutputStream os = response.getOutputStream()) {
                os.write(buffer);
            }
        }
    }
}
