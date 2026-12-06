package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Cause de perte, valeur du catalogue que le tenant désigne pour {@code production.causes-perte} (EF-50). */
public record CausePerteId(UUID valeur) {

    public CausePerteId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
