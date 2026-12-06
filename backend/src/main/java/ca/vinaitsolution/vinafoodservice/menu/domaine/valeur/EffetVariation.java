package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;

/**
 * Effet d'une variation (ADR 0104, 0151) : son rang d'application (à partir de 1), la variation, le nombre de repas qu'elle touche
 * et son effet sur chaque indicateur, mesuré après les variations qui la précèdent. Les effets s'additionnent exactement en
 * l'écart du scénario sur la référence.
 */
public record EffetVariation(int rang, Variation variation, int repasTouches, Map<Indicateur, BigDecimal> effets) {

    public EffetVariation {
        Objects.requireNonNull(variation, "variation");
        effets = Map.copyOf(effets);
    }
}
