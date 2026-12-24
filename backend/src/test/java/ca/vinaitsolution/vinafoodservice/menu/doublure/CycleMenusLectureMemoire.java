package ca.vinaitsolution.vinafoodservice.menu.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.critere.CriteresCycles;
import ca.vinaitsolution.vinafoodservice.menu.application.port.CycleMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.JourneeExceptionVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MenusDuCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.CycleMenus;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Acte;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Commentaire;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Validation;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Doublure de lecture des cycles, sur les cycles de la doublure d'écriture ; mêmes garanties que l'adaptateur (suite de contrat). */
public final class CycleMenusLectureMemoire implements CycleMenusLecture {

    private final CycleMenusRepositoryMemoire cycles;

    public CycleMenusLectureMemoire(CycleMenusRepositoryMemoire cycles) {
        this.cycles = cycles;
    }

    @Override
    public Page<CycleVue> cycles(LocataireId locataire, CriteresCycles criteres, Pagination pagination) {
        List<CycleVue> retenus = cycles.tous().stream()
                .filter(cycle -> cycle.locataire().equals(locataire))
                .filter(cycle -> criteres.sites().map(sites -> sites.contains(cycle.site().valeur())).orElse(true))
                .sorted(Comparator.comparing((CycleMenus cycle) -> cycle.planification().debut()).reversed())
                .map(CycleMenusLectureMemoire::vue).toList();
        return new Page<>(retenus.stream().skip(pagination.decalage()).limit(pagination.taille()).toList(), pagination.page(),
                pagination.taille(), retenus.size());
    }

    @Override
    public Optional<CycleDetailVue> cycle(LocataireId locataire, CycleId cycle) {
        return cycles.charger(locataire, cycle).map(trouve -> new CycleDetailVue(vue(trouve), trouve.exceptions().entrySet().stream()
                .map(exception -> new JourneeExceptionVue(exception.getKey(), exception.getValue().valeur()))
                .sorted(Comparator.comparingInt(JourneeExceptionVue::jour)).toList(), trouve.revision().version().numero(),
                trouve.repas().entrySet().stream().map(repas -> new CycleDetailVue.RepasVue(repas.getKey().jour(),
                        repas.getKey().typeRepas().valeur(), repas.getValue().stream().map(RecetteId::valeur).toList(),
                        CompositionFabrique.parMets(trouve.variantes(repas.getKey())))).toList(),
                validation(trouve.validation())));
    }

    @Override
    public Optional<MenusDuCycleVue> menus(LocataireId locataire, CycleId cycle) {
        return cycles.charger(locataire, cycle).map(trouve -> new MenusDuCycleVue(trouve.site(), trouve.menus(), trouve.planification().debut()));
    }

    private static CycleDetailVue.ValidationVue validation(Validation validation) {
        return new CycleDetailVue.ValidationVue(validation.soumission().map(evenement -> evenement.par().sujet()),
                validation.soumission().map(Acte::le), validation.decision().map(evenement -> evenement.par().sujet()),
                validation.decision().map(Acte::le), validation.commentaire().map(Commentaire::valeur));
    }

    private static CycleVue vue(CycleMenus cycle) {
        return new CycleVue(cycle.id().valeur(), cycle.site().valeur(), cycle.planification().nom().valeur(),
                cycle.planification().duree().jours(), cycle.planification().debut(), cycle.etat().name());
    }
}
