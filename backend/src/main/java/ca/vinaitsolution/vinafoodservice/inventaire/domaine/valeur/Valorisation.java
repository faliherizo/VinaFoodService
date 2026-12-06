package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/** Coût unitaire retenu pour un mouvement et sa valeur signée (quantité × coût, 4 décimales), figés à l'écriture (ADR 0124). */
public record Valorisation(BigDecimal coutUnitaire, BigDecimal valeur) {

    public Valorisation {
        Objects.requireNonNull(coutUnitaire, "coutUnitaire");
        Objects.requireNonNull(valeur, "valeur");
    }
}
