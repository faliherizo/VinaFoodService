package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;

/** Quantité telle que saisie, dans l'unité choisie (ADR 0103) ; l'une ou l'autre peut manquer, la validation le dit. */
public record QuantiteSaisie(Optional<BigDecimal> valeur, Optional<UniteId> unite) {

    public QuantiteSaisie {
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(unite, "unite");
    }
}
