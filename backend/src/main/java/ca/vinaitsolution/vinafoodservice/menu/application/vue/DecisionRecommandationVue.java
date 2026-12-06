package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.Facteur;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Décision enregistrée sur une recommandation (ADR 0143), telle que présentée : repas, mets, facteurs, verdict et auteur (sujet). */
public record DecisionRecommandationVue(UUID id, String strategie, String decision, Repas repas, Mets mets, Optional<String> motif,
                                        List<Facteur> facteurs, Trace trace) {

    /** Jour du cycle, type de repas et date du service visé. */
    public record Repas(int jour, UUID typeRepasId, LocalDate date) {
    }

    /** Mets remplacé (absent : ajout), mets proposé et surplus réemployé, avec leurs noms au moment de la décision. */
    public record Mets(Optional<UUID> remplaceId, Optional<String> remplaceNom, UUID proposeId, String proposeNom, Optional<UUID> surplusId) {
    }

    /** Version du cycle après la décision, sujet de la personne et instant. */
    public record Trace(long versionCycle, String decidePar, Instant decideLe) {
    }

    public DecisionRecommandationVue {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(repas, "repas");
        Objects.requireNonNull(mets, "mets");
        facteurs = List.copyOf(facteurs);
        Objects.requireNonNull(trace, "trace");
    }
}
