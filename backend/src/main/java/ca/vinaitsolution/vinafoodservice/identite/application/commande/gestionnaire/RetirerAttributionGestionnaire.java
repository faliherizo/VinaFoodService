package ca.vinaitsolution.vinafoodservice.identite.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.identite.application.commande.RetirerAttributionCommande;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Attribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AttributionIntrouvable;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionRepository;

/** Révoque une attribution (MT-07, CA-4) : effet à la requête suivante de l'utilisateur. */
public class RetirerAttributionGestionnaire {

    private final AttributionRepository attributions;

    public RetirerAttributionGestionnaire(AttributionRepository attributions) {
        this.attributions = attributions;
    }

    @ModificationConfiguration(domaine = "identite.attribution.retirer", objet = "attribution")
    public void traiter(RetirerAttributionCommande commande) {
        Attribution attribution = attributions.charger(commande.locataire(), commande.attribution())
                .filter(trouvee -> trouvee.cible().utilisateur().equals(commande.utilisateur()))
                .orElseThrow(AttributionIntrouvable::new);
        attributions.retirer(attribution);
    }
}
