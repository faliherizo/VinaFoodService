package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioResumeVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ScenarioVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.ScenarioId;

import java.util.Optional;

/** Scénarios de simulation enregistrés d'un cycle, lus par projection (ADR 0003, 0151). */
public interface ScenariosLecture {

    /** Du plus récent au plus ancien. */
    Page<ScenarioResumeVue> scenarios(LocataireId locataire, CycleId cycle, Pagination pagination);

    /** Le scénario du cycle ; vide s'il est inconnu, d'un autre cycle ou d'un autre tenant. */
    Optional<ScenarioVue> scenario(LocataireId locataire, CycleId cycle, ScenarioId scenario);
}
