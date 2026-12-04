package controller;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import model.bean.DropPoint;
import model.bean.Reclamo;
import model.bean.Segnalazione;
import model.bean.SegnalazioneOggetto;
import model.bean.Utente;
import model.bean.enums.ModalitaConsegna;
import model.bean.enums.StatoSegnalazione;
import model.dao.ReclamoDAO;
import model.service.DropPointService;
import model.service.EmailService;
import model.service.SegnalazioneService;
import model.service.UtenteService;

import java.io.IOException;
import java.security.SecureRandom;

@WebServlet(name = "GestioneReclamoServlet", value = "/gestione-reclamo")
public class GestioneReclamoServlet extends HttpServlet {

    private static final String CODICE_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODICE_LEN = 6;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final ReclamoDAO reclamoDAO = new ReclamoDAO();
    private final SegnalazioneService segnalazioneService = new SegnalazioneService();
    private final EmailService emailService = new EmailService();
    private final UtenteService utenteService = new UtenteService();
    private final DropPointService dropPointService = new DropPointService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String action = request.getParameter("action");
        HttpSession session = request.getSession(false);

        Utente utente = (session != null) ? (Utente) session.getAttribute("utente") : null;
        DropPoint dropPoint = (session != null) ? (DropPoint) session.getAttribute("dropPoint") : null;

        if (utente == null && dropPoint == null) {
            response.sendRedirect("login");
            return;
        }

        // --- DROP-POINT: Conferma Ritiro ---
        if ("conferma_ritiro".equals(action)) {
            if (dropPoint == null) { response.sendRedirect("login"); return; }
            try {
                long idReclamo = Long.parseLong(request.getParameter("idReclamo"));
                long idSegnalazione = Long.parseLong(request.getParameter("idSegnalazione"));
                String codice = request.getParameter("codiceConsegna");

                boolean successo = segnalazioneService.accettaReclamoEChiudiSegnalazione(idReclamo, idSegnalazione, codice);
                response.sendRedirect("area-drop-point?msg=" + (successo ? "successo_consegna" : "codice_errato"));
            } catch (Exception e) {
                response.sendRedirect("area-drop-point?err=errore");
            }
            return;
        }

        // --- UTENTI (Finder/Owner) ---
        if (utente == null) { response.sendRedirect("login"); return; }

        try {
            if ("invia".equals(action)) {
                long idSegnalazione = Long.parseLong(request.getParameter("idSegnalazione"));
                Segnalazione s = segnalazioneService.trovaPerId(idSegnalazione);

                if (s == null || s.getStato() != StatoSegnalazione.APERTA) {
                    response.sendRedirect("dettaglio-segnalazione?id=" + idSegnalazione + "&msg=segnalazione_chiusa");
                    return;
                }
                if (reclamoDAO.doRetrieveBySegnalazioneAndUtente(idSegnalazione, utente.getId()) != null) {
                    response.sendRedirect("dettaglio-segnalazione?id=" + idSegnalazione + "&msg=reclamo_esistente");
                    return;
                }

                Reclamo r = new Reclamo();
                r.setIdSegnalazione(idSegnalazione);
                r.setIdUtenteRichiedente(utente.getId());
                r.setRispostaVerifica1(request.getParameter("risposta1"));
                r.setRispostaVerifica2(request.getParameter("risposta2"));
                boolean salvato = reclamoDAO.doSave(r);

                if (salvato) {
                    Utente finder = utenteService.trovaPerId(s.getIdUtente());
                    if (finder != null && finder.getEmail() != null) {
                        emailService.inviaNotificaNuovoReclamo(finder.getEmail(), s.getTitolo(), utente.getUsername());
                    }
                }
                response.sendRedirect("dettaglio-segnalazione?id=" + idSegnalazione + "&msg=reclamo_inviato");

            } else if ("accetta".equals(action)) {
                long idReclamo = Long.parseLong(request.getParameter("idReclamo"));
                long idSegnalazione = Long.parseLong(request.getParameter("idSegnalazione"));
                Segnalazione s = segnalazioneService.trovaPerId(idSegnalazione);
                if (s == null || s.getIdUtente() != utente.getId()) {
                    response.sendRedirect("index");
                    return;
                }

                String codice = null;
                String nomeDropPoint = null;
                boolean isDropPoint = false;

                if (s instanceof SegnalazioneOggetto so && so.getModalitaConsegna() == ModalitaConsegna.DROP_POINT) {
                    isDropPoint = true;
                    codice = generaCodiceConsegna();

                    // Recupero info DropPoint per la mail
                    if (so.getIdDropPoint() != null) {
                        DropPoint dp = dropPointService.trovaPerId(so.getIdDropPoint());
                        if (dp != null) nomeDropPoint = dp.getNomeAttivita();
                    }
                }

                boolean ok = reclamoDAO.accettaReclamo(idReclamo, codice);

                if (ok) {
                    Reclamo r = reclamoDAO.doRetrieveById(idReclamo);
                    Utente richiedente = (r != null) ? utenteService.trovaPerId(r.getIdUtenteRichiedente()) : null;
                    Utente finder = utente;

                    if (richiedente != null) {
                        // MAIL 1: FINDER
                        if (finder.getEmail() != null) {
                            emailService.inviaConfermaAccettazioneFinder(
                                    finder.getEmail(),
                                    s.getTitolo(),
                                    richiedente.getNome() + " " + richiedente.getCognome(),
                                    codice,
                                    nomeDropPoint
                            );
                        }

                        // MAIL 2: OWNER
                        if (richiedente.getEmail() != null) {
                            emailService.inviaReclamoAccettatoOwner(
                                    richiedente.getEmail(),
                                    s.getTitolo(),
                                    finder.getNome() + " " + finder.getCognome(),
                                    codice
                            );
                        }
                    }
                }

                if (isDropPoint) {
                    response.sendRedirect("dettaglio-segnalazione?id=" + idSegnalazione + "&msg=attesa_ritiro");
                } else {
                    response.sendRedirect("dettaglio-segnalazione?id=" + idSegnalazione + "&msg=scambio_avviato");
                }

            } else if ("rifiuta".equals(action)) {
                long idReclamo = Long.parseLong(request.getParameter("idReclamo"));
                long idSegnalazione = Long.parseLong(request.getParameter("idSegnalazione"));
                Segnalazione s = segnalazioneService.trovaPerId(idSegnalazione);
                if (s == null || s.getIdUtente() != utente.getId()) {
                    response.sendRedirect("index");
                    return;
                }
                segnalazioneService.rifiutaReclamo(idReclamo);
                response.sendRedirect("dettaglio-segnalazione?id=" + idSegnalazione + "&msg=reclamo_rifiutato");

            } else if ("conferma_scambio".equals(action)) {
                long idReclamo = Long.parseLong(request.getParameter("idReclamo"));
                long idSegnalazione = Long.parseLong(request.getParameter("idSegnalazione"));
                Segnalazione s = segnalazioneService.trovaPerId(idSegnalazione);
                if (s == null) {
                    response.sendRedirect("index");
                    return;
                }

                boolean isFinder = (s.getIdUtente() == utente.getId());
                if (!isFinder) {
                    Reclamo r = reclamoDAO.doRetrieveById(idReclamo);
                    if (r == null || r.getIdUtenteRichiedente() != utente.getId()) {
                        response.sendRedirect("index");
                        return;
                    }
                }

                // Logica core
                boolean finito = segnalazioneService.gestisciConfermaScambio(idReclamo, isFinder);

                if (finito) {
                    if (isFinder) {
                        Utente utenteAggiornato = utenteService.trovaPerId(utente.getId());
                        session.setAttribute("utente", utenteAggiornato);
                    }

                    response.sendRedirect("dettaglio-segnalazione?id=" + idSegnalazione + "&msg=scambio_completato");
                } else {
                    response.sendRedirect("dettaglio-segnalazione?id=" + idSegnalazione + "&msg=conferma_registrata");
                }
            }
        } catch (NumberFormatException e) {
            response.sendRedirect("index");
        }
    }

    private static String generaCodiceConsegna() {
        StringBuilder sb = new StringBuilder(CODICE_LEN);
        for (int i = 0; i < CODICE_LEN; i++) {
            sb.append(CODICE_CHARS.charAt(SECURE_RANDOM.nextInt(CODICE_CHARS.length())));
        }
        return sb.toString();
    }
}