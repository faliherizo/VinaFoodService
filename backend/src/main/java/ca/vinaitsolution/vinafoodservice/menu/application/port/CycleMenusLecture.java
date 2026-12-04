package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.critere.CriteresCycles;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleDetailVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.CycleVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.Optional;

/** Projections des cycles de menus du tenant. */
public interface CycleMenusLecture {

    /** Cycles du plus récent au plus ancien premier jour, selon les critères (site, sites de la portée). */
    Page<CycleVue> cycles(LocataireId locataire, CriteresCycles criteres, Pagination pagination);

    Optional<CycleDetailVue> cycle(LocataireId locataire, CycleId cycle);
}
