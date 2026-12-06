package ca.vinaitsolution.vinafoodservice.inventaire.application.critere;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/** Filtres d'une lecture du journal : denrée, et période [du, au[ en instants (bornes des jours au fuseau du site). */
public record CriteresMouvements(Optional<DenreeId> denree, Optional<Instant> du, Optional<Instant> au) {

    public CriteresMouvements {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(du, "du");
        Objects.requireNonNull(au, "au");
    }
}
