package ca.vinaitsolution.vinafoodservice.integration.infrastructure.publication.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.integration.application.port.AvisLivraisonPublies;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.LireAvisCommandeRequete;
import ca.vinaitsolution.vinafoodservice.integration.application.requete.gestionnaire.LireAvisCommandeGestionnaire;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAviseeVue;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CommandeRattachee;

import java.util.Optional;

/** Port publié à l'approvisionnement : l'avis le plus récent d'une commande, par la requête du module (VF-53). */
public class AvisLivraisonPubliesAdaptateur implements AvisLivraisonPublies {

    private final LireAvisCommandeGestionnaire lecture;

    public AvisLivraisonPubliesAdaptateur(LireAvisCommandeGestionnaire lecture) {
        this.lecture = lecture;
    }

    @Override
    public Optional<AvisDetailVue> dernierPourCommande(LocataireId locataire, CommandeAviseeVue commande) {
        return lecture.traiter(new LireAvisCommandeRequete(locataire, new CommandeRattachee(commande.commandeId())));
    }
}
