package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.SoumettreCommandeCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

/** Soumet un brouillon à la validation (VF-09) ; refusée si rien n'est commandé. */
public class SoumettreCommandeGestionnaire {

    private final AccesCommandes acces;
    private final Horloge horloge;

    public SoumettreCommandeGestionnaire(AccesCommandes acces, Horloge horloge) {
        this.acces = acces;
        this.horloge = horloge;
    }

    public VersionEnregistreeVue traiter(SoumettreCommandeCommande commande) {
        CommandeFournisseur trouvee = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.ECRIRE);
        trouvee.soumettre(new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        acces.commandes().enregistrer(trouvee, commande.versionLue());
        return new VersionEnregistreeVue(trouvee.revision().version().numero());
    }
}
