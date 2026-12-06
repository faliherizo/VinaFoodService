package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Services observés d'un repas sur la fenêtre d'historique, du premier au dernier jour inclus. */
public record HistoriquePopularite(LocalDate du, LocalDate au, List<ObservationPopularite> observations) {

    public HistoriquePopularite {
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
        observations = List.copyOf(observations);
    }
}
