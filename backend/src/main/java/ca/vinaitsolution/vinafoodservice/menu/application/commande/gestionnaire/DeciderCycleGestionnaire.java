package ca.vinaitsolution.vinafoodservice.menu.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Modification;
import ca.vinaitsolution.vinafoodservice.menu.application.commande.DeciderCycleCommande;
import ca.vinaitsolution.vinafoodservice.menu.application.port.UniteDeTravailMenu;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.ReglesApplicables;
import ca.vinaitsolution.vinafoodservice.menu.application.validator.RetourValidation;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.VersionEnregistreeVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ReglesFigees;

import java.util.Objects;

/**
 * Approuve ou retourne un cycle soumis (VF-08, CA-17 ; ADR 0120) : décision d'une autre personne que celle qui l'a soumis. Le retour
 * exige un commentaire général ou des commentaires par cellule (VF-90). L'approbation fige les règles actives qui visent le site du
 * cycle et, pour une nouvelle version, remplace la version précédente encore approuvée, dans la même transaction (ADR 0205).
 */
public class DeciderCycleGestionnaire {

    private final AccesCycle acces;
    private final Services services;

    /** Règles applicables, validation du retour, unité de travail et horloge. */
    public record Services(ReglesApplicables regles, RetourValidation retours, UniteDeTravailMenu unite, Horloge horloge) {

        public Services {
            Objects.requireNonNull(regles, "regles");
            Objects.requireNonNull(retours, "retours");
            Objects.requireNonNull(unite, "unite");
            Objects.requireNonNull(horloge, "horloge");
        }
    }

    public DeciderCycleGestionnaire(AccesCycle acces, Services services) {
        this.acces = acces;
        this.services = services;
    }

    public VersionEnregistreeVue traiter(DeciderCycleCommande commande) {
        return services.unite().executer(() -> decider(commande));
    }

    private VersionEnregistreeVue decider(DeciderCycleCommande commande) {
        RetourValidation.borner(commande.decision());
        CycleMenus cycle = acces.exiger(commande.locataire(), commande.cycle(), PermissionMenu.VALIDER);
        Modification modification = new Modification(commande.versionLue(), commande.auteur(), services.horloge().maintenant());
        if (commande.decision().estApprobation()) {
            cycle.approuver(new ReglesFigees(modification.le(), services.regles().auSite(cycle.locataire(), cycle.site())), modification);
            cycle.lignee().precedente().ifPresent(precedente -> remplacer(commande, precedente));
        } else {
            cycle.retourner(services.retours().valider(cycle, commande.decision()), modification);
        }
        acces.cycles().enregistrer(cycle, commande.versionLue());
        return new VersionEnregistreeVue(cycle.revision().version().numero());
    }

    /** La version précédente, si elle est encore approuvée, est remplacée par celle-ci (ADR 0205) ; sinon, rien ne change. */
    private void remplacer(DeciderCycleCommande commande, CycleId precedente) {
        acces.cycles().charger(commande.locataire(), precedente).filter(lue -> lue.etat().seReprend()).ifPresent(lue -> {
            Modification modification = new Modification(lue.revision().version(), commande.auteur(), services.horloge().maintenant());
            lue.remplacer(modification);
            acces.cycles().enregistrer(lue, modification.versionLue());
        });
    }
}
