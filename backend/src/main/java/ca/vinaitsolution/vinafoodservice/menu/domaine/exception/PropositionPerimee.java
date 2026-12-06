package ca.vinaitsolution.vinafoodservice.menu.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La proposition décidée n'est plus proposée (le cycle, les surplus ou l'historique ont changé, ou elle est déjà décidée) : 409. */
public class PropositionPerimee extends ConflitMetier {

    public static final String CODE = "menu.recommandation.perimee";

    public PropositionPerimee() {
        super(CODE);
    }
}
