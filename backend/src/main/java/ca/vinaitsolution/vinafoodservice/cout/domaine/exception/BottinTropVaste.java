package ca.vinaitsolution.vinafoodservice.cout.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Le bottin compte trop de recettes actives pour retrouver par parcours celles qu'on demande (au-delà de 10 000) : refus explicite,
 * jamais un coût calculé sur une partie des recettes (normes §5).
 */
public class BottinTropVaste extends ConflitMetier {

    public static final String CODE = "cout.bottin.trop-vaste";

    public BottinTropVaste() {
        super(CODE);
    }
}
