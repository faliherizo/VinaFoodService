package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionLecture;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireCommandeRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LireReceptionRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.ReceptionDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.EtatCommandeFournisseur;

import java.util.Optional;

/**
 * La réception d'une commande envoyée visible de l'utilisateur (le fournisseur rattaché voit celles de ses bons : retours et demande
 * de remboursement compris, ADR 0101) ; vide pour une commande invisible ou qui n'est pas envoyée (404).
 */
public class LireReceptionGestionnaire {

    private final LireCommandeGestionnaire commandes;
    private final ReceptionLecture receptions;

    public LireReceptionGestionnaire(LireCommandeGestionnaire commandes, ReceptionLecture receptions) {
        this.commandes = commandes;
        this.receptions = receptions;
    }

    public Optional<ReceptionDetailVue> traiter(LireReceptionRequete requete) {
        return commandes.traiter(new LireCommandeRequete(requete.locataire(), requete.commande()))
                .filter(commande -> EtatCommandeFournisseur.ENVOYEE.name().equals(commande.etat()))
                .map(commande -> new ReceptionDetailVue(commande, receptions.reception(requete.locataire(), requete.commande())));
    }
}
