package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Unité principale d'une denrée et ses conversions vers elle (unité → facteur, ADR 0108) : l'inventaire tient chaque quantité dans
 * l'unité principale, arrondie à 3 décimales après conversion.
 */
public record ConversionsDenree(UniteId unitePrincipale, Map<UUID, BigDecimal> facteurs) {

    public ConversionsDenree {
        Objects.requireNonNull(unitePrincipale, "unitePrincipale");
        facteurs = Map.copyOf(facteurs);
    }

    /** Quantité dans l'unité principale ; vide si l'unité n'est pas convertible. */
    public Optional<BigDecimal> enUnitePrincipale(BigDecimal quantite, UniteId unite) {
        if (unite.equals(unitePrincipale)) {
            return Optional.of(quantite);
        }
        return Optional.ofNullable(facteurs.get(unite.valeur()))
                .map(facteur -> quantite.multiply(facteur).setScale(BornesQuantite.DECIMALES, RoundingMode.HALF_UP));
    }

    /** Unités de compte admises : l'unité principale, puis les unités convertibles, triées. */
    public List<UUID> unites() {
        return Stream.concat(Stream.of(unitePrincipale.valeur()), facteurs.keySet().stream().sorted()).distinct().toList();
    }
}
