package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Versions d'un secret pendant sa rotation (ADR 0188) : la courante signe et authentifie tout appel sortant ; la précédente, tant que le
 * coffre la garde, n'est acceptée qu'à la vérification d'une signature entrante, le temps que le fournisseur adopte la nouvelle.
 */
public record VersionsSecret(ValeurSecrete courante, Optional<ValeurSecrete> precedente) {

    public VersionsSecret {
        Objects.requireNonNull(courante, "courante");
        Objects.requireNonNull(precedente, "precedente");
        precedente = precedente.filter(version -> !version.equals(courante));
    }

    /** Secret sans version précédente. */
    public static VersionsSecret seule(ValeurSecrete courante) {
        return new VersionsSecret(courante, Optional.empty());
    }

    /** Versions acceptées à la vérification d'une signature entrante : la courante d'abord, puis la précédente. */
    public List<ValeurSecrete> accepteesEnVerification() {
        return precedente.map(version -> List.of(courante, version)).orElseGet(() -> List.of(courante));
    }
}
