package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.List;
import java.util.Objects;

/** Ce qu'une stratégie connaît d'un repas à prévoir : le prévu par les contingents, l'historique observé, le minimum requis. */
public record ContextePrevision(int prevu, List<Observation> historique, MinimumObservations minimum) {

    public ContextePrevision {
        Objects.requireNonNull(minimum, "minimum");
        historique = List.copyOf(historique);
    }
}
