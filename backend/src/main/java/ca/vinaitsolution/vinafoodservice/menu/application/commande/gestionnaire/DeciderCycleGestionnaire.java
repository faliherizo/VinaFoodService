package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DeciderCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

/**
 * Approuve ou retourne un cycle soumis (VF-08, CA-17 ; ADR 0120) : décision d'une autre personne que celle qui l'a soumis ; le retour
 * exige un commentaire.
 */
public class DeciderCycleGestionnaire {

    private final AccesCycle acces;
    private final Horloge horloge;

    public DeciderCycleGestionnaire(AccesCycle acces, Horloge horloge) {
        this.acces = acces;
        this.horloge = horloge;
    }

    public VersionEnregistreeVue traiter(DeciderCycleCommande commande) {
        CycleMenus cycle = acces.exiger(commande.locataire(), commande.cycle(), PermissionMenu.VALIDER);
        Modification modification = new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant());
        if (commande.decision().estApprobation()) {
            cycle.approuver(modification);
        } else {
            cycle.retourner(new Commentaire(commande.decision().commentaire().orElse("")), modification);
        }
        acces.cycles().enregistrer(cycle, commande.versionLue());
        return new VersionEnregistreeVue(cycle.revision().version().numero());
    }
}
