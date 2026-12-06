package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Ingrédient d'un mets pour une portion (VF-20) : sa denrée, sa quantité dans l'unité principale (absente si l'unité de la recette
 * ne se convertit pas) et le coût par unité principale de l'offre retenue au site (absent sans offre).
 */
public record IngredientParPortion(UUID denree, Optional<BigDecimal> quantite, Optional<BigDecimal> coutUnitaire) {

    public IngredientParPortion {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(coutUnitaire, "coutUnitaire");
    }

    /** Chiffré si la quantité et le coût unitaire sont connus. */
    public boolean estChiffre() {
        return quantite.isPresent() && coutUnitaire.isPresent();
    }
}
