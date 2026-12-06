package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.time.LocalDate;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Service observé d'un repas (VF-17) : les portions servies de chaque type de plat offert ce jour-là, et les contingents présents.
 * Au moins une portion servie : un repas sans service n'observe aucune préférence.
 */
public record ObservationPopularite(LocalDate jour, Map<TypePlatId, BigDecimal> portions, Set<ContingentId> contingents) {

    public ObservationPopularite {
        Objects.requireNonNull(jour, "jour");
        portions = Map.copyOf(portions);
        contingents = Set.copyOf(contingents);
        if (portions.values().stream().anyMatch(valeur -> valeur.signum() < 0) || total(portions).signum() <= 0) {
            throw new IllegalArgumentException("Service observé sans portion servie : " + jour);
        }
    }

    public ChoixOfferts configuration() {
        return ChoixOfferts.de(portions.keySet());
    }

    /** Part du type parmi les portions servies du repas, de 0 à 1 ; 0 pour un type non offert. */
    public BigDecimal part(TypePlatId type) {
        return portions.getOrDefault(type, BigDecimal.ZERO).divide(total(portions), MathContext.DECIMAL64);
    }

    private static BigDecimal total(Map<TypePlatId, BigDecimal> portions) {
        return portions.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
