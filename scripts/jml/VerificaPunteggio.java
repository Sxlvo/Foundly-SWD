package model.service;

import model.bean.Utente;
import org.jmlspecs.runtime.JmlAssertionError;

public class VerificaPunteggio {
    public static void main(String[] args) {
        var utente = new Utente();

        int[] punteggi = {0, 99, 100, 149, 150};
        String[] badgeAttesi = {"OCCHIO_DI_FALCO", "OCCHIO_DI_FALCO", "DETECTIVE", "DETECTIVE", "SHERLOCK_HOLMES"};
        for (int i = 0; i < punteggi.length; i++) {
            int punteggio = punteggi[i];
            utente.setPunteggio(punteggio);
            if (utente.getPunteggio() != punteggio || !badgeAttesi[i].equals(BadgePerPunteggio.calcola(punteggio))) {
                throw new AssertionError("Punteggio o badge inatteso per " + punteggio);
            }
            System.out.printf("%d → %s%n", punteggio, badgeAttesi[i]);
        }

        try {
            utente.setPunteggio(-1);
            throw new AssertionError("RAC non ha rilevato il punteggio negativo");
        } catch (JmlAssertionError.Precondition expected) {
            System.out.println("RAC ha rilevato la violazione della precondizione con -1");
        }
        if (utente.getPunteggio() != 150) {
            throw new AssertionError("Il tentativo non valido ha cambiato il punteggio");
        }
    }
}
