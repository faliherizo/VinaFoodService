package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Attribution d'une variation de coût (EF-16, ADR 0128) : due aux prix des denrées, à la composition des recettes (ingrédients d'une
 * nouvelle version) et aux recettes servies (portions et assortiment des mets). Les trois parts somment l'écart.
 */
public record Attribution(BigDecimal prix, BigDecimal ingredients, BigDecimal recettes) {

    public static final Attribution NULLE = new Attribution(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);

    public Attribution {
        Objects.requireNonNull(prix, "prix");
        Objects.requireNonNull(ingredients, "ingredients");
        Objects.requireNonNull(recettes, "recettes");
    }

    public Attribution plus(Attribution autre) {
        return new Attribution(prix.add(autre.prix), ingredients.add(autre.ingredients), recettes.add(autre.recettes));
    }

    public BigDecimal total() {
        return prix.add(ingredients).add(recettes);
    }
}
