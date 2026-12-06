package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/** Part prévue d'un type de plat parmi les choix d'un repas, en pourcentage (une décimale), et son intervalle (± un écart type). */
public record PartPopularite(TypePlatId type, BigDecimal pourcentage, BigDecimal minimum, BigDecimal maximum) {

    public PartPopularite {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(pourcentage, "pourcentage");
        Objects.requireNonNull(minimum, "minimum");
        Objects.requireNonNull(maximum, "maximum");
    }
}
