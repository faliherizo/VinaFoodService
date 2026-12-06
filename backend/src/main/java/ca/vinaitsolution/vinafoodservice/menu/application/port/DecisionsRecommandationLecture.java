package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionRecommandationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Décisions enregistrées sur les recommandations (ADR 0143). */
public interface DecisionsRecommandationLecture {

    /** Décisions du cycle, de la plus récente à la plus ancienne. */
    Page<DecisionRecommandationVue> decisions(LocataireId locataire, CycleId cycle, Pagination pagination);

    /** Clés des propositions déjà décidées pour ce cycle : elles ne sont plus proposées. */
    @LectureComposeeBornee(borne = "une clé par proposition décidée du cycle")
    Set<String> cles(LocataireId locataire, CycleId cycle);

    /** Dernière décision sur le réemploi de chacun de ces surplus (au plus 100), tous cycles confondus. */
    @LectureComposeeBornee(borne = "au plus 100 surplus d'un site à un jour")
    Map<UUID, DecisionRecommandationVue> reemplois(LocataireId locataire, Set<UUID> surplus);
}
