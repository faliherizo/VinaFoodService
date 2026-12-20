package ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireAvisRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.service.PorteeEchanges;
import ca.vinaitsolution.vinafoodservice.integration.application.service.RapprochementAvis;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.AvisLivraison;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.AvisLivraisonRepository;

import java.util.Optional;

/**
 * Avis de livraison et sa comparaison à la commande (EF-41) : constats expliqués, que la réception (VF-10) reprend comme pré-remplissage.
 * Un avis d'un site hors de la portée de l'utilisateur est introuvable (ADR 0101).
 */
public class LireAvisGestionnaire {

    private final AvisLivraisonRepository avis;
    private final RapprochementAvis rapprochement;
    private final PorteeEchanges portee;

    public LireAvisGestionnaire(AvisLivraisonRepository avis, RapprochementAvis rapprochement, PorteeEchanges portee) {
        this.avis = avis;
        this.rapprochement = rapprochement;
        this.portee = portee;
    }

    public Optional<AvisDetailVue> traiter(LireAvisRequete requete) {
        return avis.charger(requete.locataire(), requete.avis()).filter(this::estVisible).map(rapprochement::detail);
    }

    private boolean estVisible(AvisLivraison trouve) {
        return portee.sitesDesAvis().map(sites -> sites.contains(trouve.rattachement().site())).orElse(true);
    }
}
