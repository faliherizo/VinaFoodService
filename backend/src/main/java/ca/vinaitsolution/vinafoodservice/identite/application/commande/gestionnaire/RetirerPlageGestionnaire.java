package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerPlageCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.PlageIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.PlageReseauRepository;

/** La plage n'est plus interne : le second facteur y sera exigé dès la connexion suivante. Journalisé (MT-05). */
public class RetirerPlageGestionnaire {

    private final PlageReseauRepository plages;

    public RetirerPlageGestionnaire(PlageReseauRepository plages) {
        this.plages = plages;
    }

    @ModificationConfiguration(domaine = "identite.plage-interne.retirer", objet = "id")
    public void traiter(RetirerPlageCommande commande) {
        if (!plages.retirer(commande.locataire(), commande.id())) {
            throw new PlageIntrouvable();
        }
    }
}
