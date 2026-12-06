package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Contrôle commun des réglages entiers de la popularité et des quantités : une valeur saisie dans ses bornes, sinon 400 sur son champ. */
final class BornesEntieres {

    private BornesEntieres() {
    }

    /** Bornes incluses d'un réglage. */
    record Bornes(int minimum, int maximum) {
    }

    static void verifier(Integer valeur, Bornes bornes, String champ, String code) {
        if (valeur == null || valeur < bornes.minimum() || valeur > bornes.maximum()) {
            throw ValidationEchouee.surLeChamp(champ, code);
        }
    }
}
