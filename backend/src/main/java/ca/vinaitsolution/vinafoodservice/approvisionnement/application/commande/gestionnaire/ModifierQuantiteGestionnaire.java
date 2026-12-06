package ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.commande.ModifierQuantiteCommande;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.service.AccesCommandes;
import ca.vinaitsolution.vinafoodservice.approvisionnement.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.entite.CommandeFournisseur;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.PermissionApprovisionnement;
import ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur.QuantiteCommandee;
import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;

/** Remplace la quantité commandée d'une ligne d'un brouillon, sur la version lue (VF-09) ; la proposition reste affichée à côté. */
public class ModifierQuantiteGestionnaire {

    private final AccesCommandes acces;
    private final Horloge horloge;

    public ModifierQuantiteGestionnaire(AccesCommandes acces, Horloge horloge) {
        this.acces = acces;
        this.horloge = horloge;
    }

    public VersionEnregistreeVue traiter(ModifierQuantiteCommande commande) {
        QuantiteCommandee quantite = new QuantiteCommandee(commande.ligne().quantite());
        CommandeFournisseur trouvee = acces.exiger(commande.locataire(), commande.commande(), PermissionApprovisionnement.ECRIRE);
        trouvee.commander(commande.ligne().denree(), quantite, new Modification(commande.versionLue(), commande.auteur(),
                horloge.maintenant()));
        acces.commandes().enregistrer(trouvee, commande.versionLue());
        return new VersionEnregistreeVue(trouvee.revision().version().numero());
    }
}
