package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireAvisCommandeRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.RapprochementAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;

import java.util.Optional;

/**
 * Avis de livraison le plus récent d'une commande, comparé à elle (VF-53, EF-41) : servi à la réception par le port publié
 * {@code AvisLivraisonPublies}. La portée de l'utilisateur n'est pas appliquée ici : la réception ne le demande que pour une commande
 * qu'elle a déjà trouvée visible (ADR 0101).
 */
public class LireAvisCommandeGestionnaire {

    private final AvisLivraisonRepository avis;
    private final RapprochementAvis rapprochement;

    public LireAvisCommandeGestionnaire(AvisLivraisonRepository avis, RapprochementAvis rapprochement) {
        this.avis = avis;
        this.rapprochement = rapprochement;
    }

    public Optional<AvisDetailVue> traiter(LireAvisCommandeRequete requete) {
        return avis.dernierPourCommande(requete.locataire(), requete.commande()).map(rapprochement::detail);
    }
}
