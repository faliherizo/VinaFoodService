package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireCommandeRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireReceptionRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatReception;
import ca.vinaitsolution.vinafoodservice.integration.application.port.AvisLivraisonPublies;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.AvisDetailVue;
import ca.vinaitsolution.vinafoodservice.integration.application.vue.CommandeAviseeVue;

import java.util.Optional;

/**
 * La réception d'une commande envoyée visible de l'utilisateur (le fournisseur rattaché voit celles de ses bons : retours et demande
 * de remboursement compris, ADR 0101) ; vide pour une commande invisible ou qui n'est pas envoyée (404). Tant qu'elle n'est pas
 * attestée, l'avis de livraison le plus récent du fournisseur l'accompagne (VF-53, EF-41), lu par le port publié du module integration
 * pour cette commande déjà trouvée visible : la saisie le propose, la personne confirme ou corrige.
 */
public class LireReceptionGestionnaire {

    private final LireCommandeGestionnaire commandes;
    private final ReceptionLecture receptions;
    private final AvisLivraisonPublies avis;

    public LireReceptionGestionnaire(LireCommandeGestionnaire commandes, ReceptionLecture receptions, AvisLivraisonPublies avis) {
        this.commandes = commandes;
        this.receptions = receptions;
        this.avis = avis;
    }

    public Optional<ReceptionDetailVue> traiter(LireReceptionRequete requete) {
        return commandes.traiter(new LireCommandeRequete(requete.locataire(), requete.commande()))
                .filter(commande -> EtatCommandeFournisseur.ENVOYEE.name().equals(commande.etat()))
                .map(commande -> detail(requete, commande));
    }

    private ReceptionDetailVue detail(LireReceptionRequete requete, CommandeDetailVue commande) {
        Optional<ReceptionVue> reception = receptions.reception(requete.locataire(), requete.commande());
        boolean estAttestee = reception.filter(lue -> lue.suivi().etat() == EtatReception.ATTESTEE).isPresent();
        Optional<AvisDetailVue> annonce = estAttestee ? Optional.empty()
                : avis.dernierPourCommande(requete.locataire(), new CommandeAviseeVue(requete.commande().valeur()));
        return new ReceptionDetailVue(commande, reception, annonce);
    }
}
