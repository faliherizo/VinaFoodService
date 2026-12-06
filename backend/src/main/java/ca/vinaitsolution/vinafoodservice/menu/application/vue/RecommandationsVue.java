package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Horizon;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Recommandations;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Recommandations d'une stratégie pour un cycle (VF-19) : le cycle (version, état), la stratégie et celles offertes, l'horizon, les
 * propositions et les surplus sans réemploi, les noms des mets en cause et les facteurs d'ensemble (ADR 0104).
 */
public record RecommandationsVue(Cycle cycle, String strategie, List<String> strategies, Horizon horizon, Recommandations recommandations,
                                 Map<RecetteId, String> noms, List<Facteur> facteurs) {

    /** Cycle lu : identifiant, version, état et s'il se modifie. */
    public record Cycle(UUID id, long version, String etat, boolean modifiable) {
    }

    public RecommandationsVue {
        Objects.requireNonNull(cycle, "cycle");
        Objects.requireNonNull(strategie, "strategie");
        strategies = List.copyOf(strategies);
        Objects.requireNonNull(horizon, "horizon");
        Objects.requireNonNull(recommandations, "recommandations");
        noms = Map.copyOf(noms);
        facteurs = List.copyOf(facteurs);
    }

    public Optional<String> nom(RecetteId recette) {
        return Optional.ofNullable(noms.get(recette));
    }
}
