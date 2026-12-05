package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Unité principale d'une denrée et ses conversions vers elle (unité → facteur, ADR 0108) : la quantité d'une recette se chiffre dans
 * l'unité principale (VF-06, CA-3).
 */
public record ConversionsDenree(UUID unitePrincipale, Map<UUID, BigDecimal> facteurs) {

    public ConversionsDenree {
        Objects.requireNonNull(unitePrincipale, "unitePrincipale");
        facteurs = Map.copyOf(facteurs);
    }

    /** Quantité dans l'unité principale : telle quelle dans l'unité principale, × facteur de la conversion ; vide si inconvertible. */
    public Optional<BigDecimal> enUnitePrincipale(BigDecimal quantite, UUID unite) {
        if (unite.equals(unitePrincipale)) {
            return Optional.of(quantite);
        }
        return Optional.ofNullable(facteurs.get(unite)).map(quantite::multiply);
    }
}
