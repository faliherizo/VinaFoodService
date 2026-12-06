package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.RecommanderRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.service.Recommandeur;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.RecommandationsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CodeRecommandation;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.EtatCycle;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.List;
import java.util.Optional;

/**
 * Recommandations d'une stratégie pour un cycle (VF-19 ; EF-26, EF-48, EF-49 ; ADR 0104, 0143), lues par projections et calculées à
 * la lecture : rien n'est écrit. Vide si le cycle est inconnu, d'un autre tenant ou hors portée.
 */
public class RecommanderGestionnaire {

    private final AccesLectureCycle acces;
    private final Recommandeur recommandeur;
    private final Horloge horloge;

    public RecommanderGestionnaire(AccesLectureCycle acces, Recommandeur recommandeur, Horloge horloge) {
        this.acces = acces;
        this.recommandeur = recommandeur;
        this.horloge = horloge;
    }

    public Optional<RecommandationsVue> traiter(RecommanderRequete requete) {
        CodeRecommandation code = requete.strategie().map(CodeRecommandation::new).orElseGet(() -> recommandeur.registre().codes().getFirst());
        recommandeur.registre().exiger(code);
        Horizon horizon = requete.periode().horizon(horloge.aujourdhui());
        return acces.menus(requete.locataire(), requete.cycle(), List.of(PermissionMenu.LIRE.code()))
                .flatMap(menus -> acces.lecture().cycle(requete.locataire(), requete.cycle()).map(detail -> vue(requete, menus, detail,
                        new Recommandeur.Demande(code, horizon))));
    }

    private RecommandationsVue vue(RecommanderRequete requete, MenusDuCycleVue menus, CycleDetailVue detail, Recommandeur.Demande demande) {
        Recommandeur.Resultat resultat = recommandeur.recommander(requete.locataire(), requete.cycle(), menus, demande);
        return new RecommandationsVue(new RecommandationsVue.Cycle(detail.cycle().id(), detail.version(), detail.cycle().etat(),
                EtatCycle.valueOf(detail.cycle().etat()).estModifiable()), demande.code().valeur(),
                recommandeur.registre().codes().stream().map(CodeRecommandation::valeur).toList(), demande.horizon(),
                resultat.recommandations(), resultat.noms(), resultat.facteurs());
    }
}
