package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.DecisionsRecommandationLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.DecisionRecommandationVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.CycleId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.DecisionRecommandationDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.mappeur.RecommandationPersistanceMappeur;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Décisions sur les recommandations : pagination en base, de la plus récente à la plus ancienne (ADR 0143). */
@Component
public class DecisionsRecommandationLectureAdaptateur implements DecisionsRecommandationLecture {

    private final DecisionRecommandationDepot depot;
    private final PorteeLocataire portee;

    public DecisionsRecommandationLectureAdaptateur(DecisionRecommandationDepot depot, PorteeLocataire portee) {
        this.depot = depot;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<DecisionRecommandationVue> decisions(LocataireId locataire, CycleId cycle, Pagination pagination) {
        portee.appliquer(locataire);
        org.springframework.data.domain.Page<DecisionRecommandationVue> lue = depot.duCycle(locataire.valeur(), cycle.valeur(),
                PageRequest.of(pagination.page() - 1, pagination.taille())).map(RecommandationPersistanceMappeur::vue);
        return new Page<>(lue.getContent(), pagination.page(), pagination.taille(), lue.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "une clé par proposition décidée du cycle")
    public Set<String> cles(LocataireId locataire, CycleId cycle) {
        portee.appliquer(locataire);
        return Set.copyOf(depot.cles(locataire.valeur(), cycle.valeur()));
    }

    @Override
    @Transactional(readOnly = true)
    @LectureComposeeBornee(borne = "au plus 100 surplus d'un site à un jour")
    public Map<UUID, DecisionRecommandationVue> reemplois(LocataireId locataire, Set<UUID> surplus) {
        if (surplus.isEmpty()) {
            return Map.of();
        }
        portee.appliquer(locataire);
        Map<UUID, DecisionRecommandationVue> dernieres = new HashMap<>();
        depot.desSurplus(locataire.valeur(), surplus).stream().map(RecommandationPersistanceMappeur::vue)
                .forEach(vue -> vue.mets().surplusId().ifPresent(id -> dernieres.putIfAbsent(id, vue)));
        return Map.copyOf(dernieres);
    }
}
