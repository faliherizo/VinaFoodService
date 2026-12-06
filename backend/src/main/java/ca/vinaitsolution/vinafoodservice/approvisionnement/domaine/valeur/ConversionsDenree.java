package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/** Denrée vue de l'approvisionnement : nom, unité principale et conversions vers elle (unité → facteur, ADR 0108). */
public record ConversionsDenree(String nom, UniteId unitePrincipale, Map<UniteId, BigDecimal> facteurs) {

    public ConversionsDenree {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(unitePrincipale, "unitePrincipale");
        facteurs = Map.copyOf(facteurs);
    }

    /** Quantité dans l'unité principale : telle quelle dans l'unité principale, × facteur de la conversion ; vide si inconvertible. */
    public Optional<BigDecimal> enUnitePrincipale(BigDecimal quantite, UniteId unite) {
        if (unite.equals(unitePrincipale)) {
            return Optional.of(quantite);
        }
        return Optional.ofNullable(facteurs.get(unite)).map(quantite::multiply);
    }
}
