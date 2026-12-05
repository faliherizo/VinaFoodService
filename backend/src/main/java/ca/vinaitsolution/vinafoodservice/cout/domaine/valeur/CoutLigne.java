package ca.vinaitsolution.vinafoodservice.cout.domaine.valeur;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/** Ligne chiffrée (ADR 0104) : l'ingrédient et l'offre retenue, s'il y en a une ; une ligne sans offre ou inconvertible n'a pas de coût. */
public record CoutLigne(LigneACouter ligne, Optional<Offre> offre) {

    static final int CENTS = 2;

    public CoutLigne {
        Objects.requireNonNull(ligne, "ligne");
        Objects.requireNonNull(offre, "offre");
    }

    /** Vide si la ligne est chiffrée ; sinon l'unité inconvertible l'emporte sur l'absence de prix. */
    public Optional<CauseSansCout> cause() {
        if (ligne.quantite().isEmpty()) {
            return Optional.of(CauseSansCout.SANS_CONVERSION);
        }
        return offre.isEmpty() ? Optional.of(CauseSansCout.SANS_PRIX) : Optional.empty();
    }

    /** Quantité × coût unitaire, non arrondi : la recette ne s'arrondit qu'une fois. */
    public Optional<BigDecimal> coutExact() {
        return ligne.quantite().flatMap(quantite -> offre.map(retenue -> quantite.multiply(retenue.coutUnitaire())));
    }

    /** Coût affiché de la ligne, au cent (demi supérieur). */
    public Optional<BigDecimal> cout() {
        return coutExact().map(exact -> exact.setScale(CENTS, RoundingMode.HALF_UP));
    }
}
