package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import java.math.BigDecimal;
import java.util.Objects;

/** Ingrédient de la composition prévue d'une recette : denrée, quantité pour les portions de base, unité saisie. */
public record IngredientRecette(DenreeId denree, BigDecimal quantite, UniteId unite) {

    public IngredientRecette {
        Objects.requireNonNull(denree, "denree");
        Objects.requireNonNull(quantite, "quantite");
        Objects.requireNonNull(unite, "unite");
    }
}
