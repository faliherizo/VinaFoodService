package ca.vinaitsolution.vinafoodservice.cout.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Demande de coût publiée qui nomme plus de recettes que la borne d'une lecture (500, ADR 0121) : refus explicite, jamais un coût
 * calculé sur une partie des recettes (normes §5).
 */
public class DemandeDeCoutTropVaste extends RegleMetierViolee {

    public static final String CODE = "cout.demande.trop-de-recettes";

    public DemandeDeCoutTropVaste() {
        super(CODE);
    }
}
