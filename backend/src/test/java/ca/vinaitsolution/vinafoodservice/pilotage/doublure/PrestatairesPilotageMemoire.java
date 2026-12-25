package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.PrestatairesPilotage;
import ca.vinaitsolution.vinafoodservice.pilotage.application.vue.AffectationPilotageVue;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Doublure mémoire de {@link PrestatairesPilotage} : affectations par tenant ; chaque intervalle lu est retenu (VF-98). */
public final class PrestatairesPilotageMemoire implements PrestatairesPilotage {

    /** Intervalles demandés, dans l'ordre des lectures. */
    public final List<List<LocalDate>> intervalles = new ArrayList<>();

    private final Map<LocataireId, List<AffectationPilotageVue>> affectations = new HashMap<>();

    /** Affectations du tenant, modifiables. */
    public List<AffectationPilotageVue> du(LocataireId locataire) {
        return affectations.computeIfAbsent(locataire, cle -> new ArrayList<>());
    }

    @Override
    public List<AffectationPilotageVue> affectations(LocataireId locataire, LocalDate du, LocalDate au) {
        intervalles.add(List.of(du, au));
        return affectations.getOrDefault(locataire, List.of()).stream()
                .filter(affectation -> !affectation.debut().isAfter(au) && affectation.fin().map(fin -> fin.isAfter(du)).orElse(true))
                .sorted(Comparator.comparing((AffectationPilotageVue affectation) -> affectation.siteId())
                        .thenComparing(AffectationPilotageVue::debut))
                .toList();
    }
}
