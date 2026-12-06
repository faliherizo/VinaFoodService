package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Facteur d'une quantité recommandée (ADR 0104) : sa source, s'il a été retenu par le calcul, sa valeur (personnes, pourcentage,
 * portions par convive ou portions en surplus), son effet en portions et le nombre de services observés qui le fondent. La somme
 * des effets est la quantité recommandée.
 */
public record FacteurQuantite(SourceQuantite source, boolean retenu, BigDecimal valeur, int effet, int observations) {

    public FacteurQuantite {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(valeur, "valeur");
    }
}
