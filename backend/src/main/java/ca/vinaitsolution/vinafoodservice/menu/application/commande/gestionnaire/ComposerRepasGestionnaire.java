package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.ComposerRepasCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RepasValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RepasValidee;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

/**
 * Remplace les choix d'un repas du cycle et les variantes servies de ses mets (VF-89) sur la version lue (VF-08, CA-13, EF-18) ; le
 * remplacement est ajouté à l'historique du cycle dans la même transaction (CA-14, EF-27).
 */
public class ComposerRepasGestionnaire {

    private final AccesCycle acces;
    private final RepasValidation validation;
    private final Horloge horloge;

    public ComposerRepasGestionnaire(AccesCycle acces, RepasValidation validation, Horloge horloge) {
        this.acces = acces;
        this.validation = validation;
        this.horloge = horloge;
    }

    public VersionEnregistreeVue traiter(ComposerRepasCommande commande) {
        CycleMenus cycle = acces.exiger(commande.locataire(), commande.cycle(), PermissionMenu.ECRIRE);
        RepasValidee repas = validation.valider(cycle, commande);
        cycle.composer(repas.repas(), new CycleMenus.Composition(repas.choix(), repas.variantes()), repas.motif(),
                new Modification(commande.versionLue(), commande.auteur(), horloge.maintenant()));
        acces.cycles().enregistrer(cycle, commande.versionLue());
        return new VersionEnregistreeVue(cycle.revision().version().numero());
    }
}
