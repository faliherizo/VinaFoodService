package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.SolderReliquatCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesReceptions;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.Reception;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.MotifSoldeReliquat;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

/**
 * Solde le reliquat attendu d'une commande avec son motif (VF-91, EF-41), sur la version lue de sa dernière réception : plus rien n'en
 * est attendu (besoins, liste des réceptions) ; l'attestation et l'inventaire ne changent pas.
 */
public class SolderReliquatGestionnaire {

    private final AccesReceptions acces;
    private final Horloge horloge;

    public SolderReliquatGestionnaire(AccesReceptions acces, Horloge horloge) {
        this.acces = acces;
        this.horloge = horloge;
    }

    public VersionEnregistreeVue traiter(SolderReliquatCommande commande) {
        MotifSoldeReliquat motif = new MotifSoldeReliquat(commande.motif().orElse(null));
        Reception reception = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.RECEVOIR);
        reception.solderReliquat(motif, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        acces.receptions().enregistrer(reception, commande.versionLue());
        return new VersionEnregistreeVue(reception.revision().version().numero());
    }
}
