package ca.vinaitsolution.vinafoodservice.locataire.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La composition d'une offre attribuée à un tenant ne change plus (MT-10 b, règle 6) : on crée une nouvelle offre. */
public class OffreEnUsage extends ConflitMetier {

    public static final String CODE = "locataire.offre.en-usage";

    public OffreEnUsage() {
        super(CODE);
    }
}
