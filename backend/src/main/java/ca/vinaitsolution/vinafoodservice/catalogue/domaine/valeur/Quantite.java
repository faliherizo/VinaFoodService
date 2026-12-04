package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/** Quantité exprimée dans une unité du référentiel du tenant (ADR 0103) : valeur décimale, jamais de flottant. */
public record Quantite(BigDecimal valeur, UniteId unite) {

    public Quantite {
        Objects.requireNonNull(valeur, "valeur");
        Objects.requireNonNull(unite, "unite");
        valeur = Decimaux.canonique(valeur);
    }
}
