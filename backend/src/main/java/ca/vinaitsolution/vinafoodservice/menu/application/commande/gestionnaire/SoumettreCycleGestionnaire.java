package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.SoumettreCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Controles;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

/**
 * Soumet le cycle à la validation de la gestion de contrats (VF-08, CA-16 ; ADR 0120) : refusée pour un cycle vide ou qui viole une
 * règle bloquante au jour de l'horloge.
 */
public class SoumettreCycleGestionnaire {

    private final AccesCycle acces;
    private final Controles controles;
    private final Horloge horloge;

    public SoumettreCycleGestionnaire(AccesCycle acces, Controles controles, Horloge horloge) {
        this.acces = acces;
        this.controles = controles;
        this.horloge = horloge;
    }

    public VersionEnregistreeVue traiter(SoumettreCycleCommande commande) {
        CycleMenus cycle = acces.exiger(commande.locataire(), commande.cycle(), PermissionMenu.ECRIRE);
        cycle.soumettre(controles.rapport(cycle.locataire(), new MenusDuCycleVue(cycle.site(), cycle.menus(), cycle.planification().debut()), horloge.aujourdhui()),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        acces.cycles().enregistrer(cycle, commande.versionLue());
        return new VersionEnregistreeVue(cycle.revision().version().numero());
    }
}
