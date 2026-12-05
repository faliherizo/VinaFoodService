package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import java.math.BigDecimal;
import java.math.MathContext;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Denrée vue par le calcul de la valeur nutritive (ADR 0118) : son nom, son unité principale, ses conversions vers elle et ses
 * valeurs déclarées. Elle sait peser une quantité en grammes, ou dire qu'elle ne le peut pas.
 */
public record DenreeNutritive(String nom, UniteId principale, Map<UniteId, BigDecimal> conversions, Optional<ValeursDenree> valeurs) {

    public DenreeNutritive {
        Objects.requireNonNull(nom, "nom");
        Objects.requireNonNull(principale, "principale");
        Objects.requireNonNull(valeurs, "valeurs");
        conversions = Map.copyOf(conversions);
    }

    /**
     * Masse en grammes : quantité × facteur(unité → principale) ÷ facteur(gramme → principale) ; vide si l'une des deux unités
     * est inconvertible. Une quantité déjà en grammes est sa propre masse, même sans conversion déclarée vers le gramme.
     */
    public Optional<BigDecimal> masse(Quantite quantite, UniteId gramme) {
        if (quantite.unite().equals(gramme)) {
            return Optional.of(quantite.valeur());
        }
        return facteur(quantite.unite()).flatMap(versPrincipale -> facteur(gramme)
                .map(grammeVersPrincipale -> quantite.valeur().multiply(versPrincipale)
                        .divide(grammeVersPrincipale, MathContext.DECIMAL64)));
    }

    private Optional<BigDecimal> facteur(UniteId unite) {
        return unite.equals(principale) ? Optional.of(BigDecimal.ONE) : Optional.ofNullable(conversions.get(unite));
    }
}
