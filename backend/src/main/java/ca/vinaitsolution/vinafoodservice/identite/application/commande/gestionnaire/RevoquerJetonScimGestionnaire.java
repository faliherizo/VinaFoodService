package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RevoquerJetonScimCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;

/** Révoque le jeton SCIM du tenant (sans effet s'il n'en a pas) : le point SCIM refuse aussitôt tout appel. Journalisé. */
public class RevoquerJetonScimGestionnaire {

    private final JetonScimRepository jetons;

    public RevoquerJetonScimGestionnaire(JetonScimRepository jetons) {
        this.jetons = jetons;
    }

    @ModificationConfiguration(domaine = "identite.jeton-scim.revoquer")
    public void traiter(RevoquerJetonScimCommande commande) {
        jetons.retirer(commande.locataire());
    }
}
