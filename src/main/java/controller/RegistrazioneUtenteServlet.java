package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.service.UtenteService;
import model.utils.PasswordUtils;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet(name = "RegistrazioneUtenteServlet", value = "/registrazione-utente")
public class RegistrazioneUtenteServlet extends HttpServlet {

    private final UtenteService utenteService;

    public RegistrazioneUtenteServlet() {
        this(new UtenteService());
    }

    RegistrazioneUtenteServlet(UtenteService utenteService) {
        this.utenteService = utenteService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.getRequestDispatcher("/WEB-INF/jsp/registrazione_utente.jsp")
                .forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        // trim per evitare spazi “furbi”
        String nome = trimOrNull(request.getParameter("nome"));
        String cognome = trimOrNull(request.getParameter("cognome"));
        String username = trimOrNull(request.getParameter("username"));
        String email = trimOrNull(request.getParameter("email"));
        String password = request.getParameter("password"); // niente trim sulla password
        String telefono = trimOrNull(request.getParameter("telefono"));

        // Campi obbligatori
        if (isBlank(nome) || isBlank(cognome) ||
                isBlank(username) || isBlank(email) || isBlank(password) || isBlank(telefono)) {

            request.setAttribute("errore", "Tutti i campi sono obbligatori.");
            request.getRequestDispatcher("/WEB-INF/jsp/registrazione_utente.jsp")
                    .forward(request, response);
            return;
        }

        // Lunghezze massime (scegli numeri coerenti con il DB)
        if (nome.length() > 50 || cognome.length() > 50 || username.length() > 30 || email.length() > 100) {
            request.setAttribute("errore", "Uno o più campi superano la lunghezza massima consentita.");
            request.getRequestDispatcher("/WEB-INF/jsp/registrazione_utente.jsp")
                    .forward(request, response);
            return;
        }

        String erroreFormato = PasswordUtils.validateRegistrationInputs(password, email, telefono);
        if (erroreFormato != null) {
            request.setAttribute("errore", erroreFormato);
            request.getRequestDispatcher("/WEB-INF/jsp/registrazione_utente.jsp")
                    .forward(request, response);
            return;
        }

        try {
            if (utenteService.registraUtente(nome, cognome, username, email, password, telefono)) {
                response.sendRedirect(request.getContextPath() + "/login?regOk=1");
                return;
            }

            response.setStatus(HttpServletResponse.SC_CONFLICT);
            request.setAttribute("errore", "Email o Username già esistenti.");
        } catch (SQLException e) {
            log("Registrazione utente fallita. SQLState=" + e.getSQLState() + ", codice MySQL=" + e.getErrorCode());
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("errore", "Registrazione non disponibile. Riprova tra poco.");
        }

        request.getRequestDispatcher("/WEB-INF/jsp/registrazione_utente.jsp")
                .forward(request, response);
    }

    private static String trimOrNull(String s) {
        return s == null ? null : s.trim();
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
