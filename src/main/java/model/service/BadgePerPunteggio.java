package model.service;

final class BadgePerPunteggio {
    private BadgePerPunteggio() {
    }

    /*@ normal_behavior
      @   assignable \nothing;
      @   ensures punti >= 150 ==> \result == "SHERLOCK_HOLMES";
      @   ensures 100 <= punti && punti < 150 ==> \result == "DETECTIVE";
      @   ensures punti < 100 ==> \result == "OCCHIO_DI_FALCO";
      @*/
    static String calcola(int punti) {
        if (punti >= 150) {
            return "SHERLOCK_HOLMES";
        }
        if (punti >= 100) {
            return "DETECTIVE";
        }
        return "OCCHIO_DI_FALCO";
    }
}
