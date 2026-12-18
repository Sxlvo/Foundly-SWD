package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import model.service.UtenteService;

import java.io.IOException;
import java.sql.SQLException;
import java.util.regex.Pattern;

@WebServlet(name = "RegistrazioneUtenteServlet", value = "/registrazione-utente")
public class RegistrazioneUtenteServlet extends HttpServlet {

    private final UtenteService utenteService;

    public RegistrazioneUtenteServlet() {
        this(new UtenteService());
    }

    RegistrazioneUtenteServlet(UtenteService utenteService) {
        this.utenteService = utenteService;
    }

    // Pattern credenziale: 8..72 char, 1 Maiusc, 1 Minusc, 1 Numero, 1 Speciale (@$!%*?&._#-)
    private static final Pattern CREDENTIAL_REGEX = Pattern.compile(
            "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&._#-])[A-Za-z\\d@$!%*?&._#-]{8,72}$");

    // Telefono: esattamente 10 cifre
    private static final String TELEFONO_PATTERN = "^\\d{10}$";

    // Email senza backtracking quadratico e con ripetizioni limitate (anti-ReDoS e anti-StackOverflow)
    private static final Pattern EMAIL_REGEX = Pattern.compile(
            "^[^@\\s]{1,100}@[^@\\s.]{1,100}(?:\\.[^@\\s.]{1,100}){1,50}$");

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

        // Password
        if (!CREDENTIAL_REGEX.matcher(password).matches()) {
            request.setAttribute("errore",
                    "La password non rispetta i requisiti (usa solo @$!%*?&._#-).");
            request.getRequestDispatcher("/WEB-INF/jsp/registrazione_utente.jsp")
                    .forward(request, response);
            return;
        }

        // Email
        if (!EMAIL_REGEX.matcher(email).matches()) {
            request.setAttribute("errore", "Formato email non valido.");
            request.getRequestDispatcher("/WEB-INF/jsp/registrazione_utente.jsp")
                    .forward(request, response);
            return;
        }

        // Telefono
        if (!telefono.matches(TELEFONO_PATTERN)) {
            request.setAttribute("errore", "Il numero di telefono deve contenere esattamente 10 cifre.");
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
