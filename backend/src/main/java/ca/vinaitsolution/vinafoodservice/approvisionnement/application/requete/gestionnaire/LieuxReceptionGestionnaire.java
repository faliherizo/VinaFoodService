package ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.LieuxApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.requete.LieuxReceptionRequete;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.CommandesARecevoir;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.CommandeDetailVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.LieuReceptionVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;

import java.util.List;

/** Lieux de stockage du site d'une commande à recevoir, offerts au constat (VF-91) ; 404 hors portée de la réception. */
public class LieuxReceptionGestionnaire {

    private final CommandesARecevoir commandes;
    private final LieuxApprovisionnement lieux;

    public LieuxReceptionGestionnaire(CommandesARecevoir commandes, LieuxApprovisionnement lieux) {
        this.commandes = commandes;
        this.lieux = lieux;
    }

    @ReferentielBorne
    public List<LieuReceptionVue> traiter(LieuxReceptionRequete requete) {
        CommandeDetailVue commande = commandes.exiger(requete.locataire(), requete.commande());
        return lieux.lieux(requete.locataire(), new SiteId(commande.commande().destination().siteId()));
    }
}
