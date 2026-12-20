package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import java.util.Objects;
import java.util.UUID;

/** Taux de change du référentiel du tenant (ADR 0172). */
public record TauxChangeId(UUID valeur) {

    public TauxChangeId {
        Objects.requireNonNull(valeur, "valeur");
    }
}
