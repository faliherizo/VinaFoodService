package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ConfirmerCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.OrigineConfirmation;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

/**
 * Confirme une commande envoyée (VF-92, EF-37 ; ADR 0206) : une personne qui valide les commandes du site consigne l'accord du
 * fournisseur reçu hors de la plateforme (origine interne). L'espace fournisseur (VF-93) appellera la même transition du domaine.
 */
public class ConfirmerCommandeGestionnaire {

    private final AccesCommandes acces;
    private final Horloge horloge;

    public ConfirmerCommandeGestionnaire(AccesCommandes acces, Horloge horloge) {
        this.acces = acces;
        this.horloge = horloge;
    }

    public VersionEnregistreeVue traiter(ConfirmerCommandeCommande commande) {
        CommandeFournisseur trouvee = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.VALIDER);
        trouvee.confirmer(OrigineConfirmation.INTERNE, new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        acces.commandes().enregistrer(trouvee, commande.versionLue());
        return new VersionEnregistreeVue(trouvee.revision().version().numero());
    }
}
