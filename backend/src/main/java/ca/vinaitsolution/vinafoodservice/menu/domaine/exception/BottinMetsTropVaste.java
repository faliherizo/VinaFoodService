package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Le bottin compte trop de mets actifs pour retrouver par parcours ceux d'un cycle (au-delà de 10 000) : refus explicite, jamais un
 * contrôle fait sur une partie des mets.
 */
public class BottinMetsTropVaste extends ConflitMetier {

    public static final String CODE = "menu.mets.bottin-trop-vaste";

    public BottinMetsTropVaste() {
        super(CODE);
    }
}
