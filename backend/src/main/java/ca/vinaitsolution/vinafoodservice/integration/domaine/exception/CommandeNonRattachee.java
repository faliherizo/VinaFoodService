package ca.vinaitsolution.vinafoodservice.integration.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/** L'avis annonce une commande que ce fournisseur n'a pas reçue (inconnue, d'un autre fournisseur ou non envoyée) : 422. */
public class CommandeNonRattachee extends RegleMetierViolee {

    public static final String CODE = "integration.echanges.avis-commande-inconnue";

    public CommandeNonRattachee() {
        super(CODE);
    }
}
