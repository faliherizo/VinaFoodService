package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** Lecture d'une recommandation au-delà de ses bornes (mets connus, types de plat candidats) : 422, jamais une troncature (ADR 0143). */
public class RecommandationTropVaste extends RegleMetierViolee {

    public static final String CODE = "menu.recommandation.trop-vaste";

    public RecommandationTropVaste() {
        super(CODE);
    }
}
