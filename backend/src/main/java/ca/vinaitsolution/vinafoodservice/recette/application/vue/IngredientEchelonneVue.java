package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Ingredient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/**
 * Ingrédient mis à l'échelle (EF-05) : son rang, sa ligne effective (après substitution, EF-02), sa denrée (absente si le catalogue
 * ne la connaît plus), la quantité à produire dans l'unité de la recette et, si une conversion existe, dans l'unité principale de
 * la denrée ; pour une composante substituable, ses choix possibles (la denrée prévue d'abord), vide sinon.
 */
public record IngredientEchelonneVue(int rang, Ingredient ingredient, Optional<DenreeIngredientVue> denree,
                                     BigDecimal quantiteAProduire, Optional<BigDecimal> enUnitePrincipale, List<ComposanteVue> composantes) {

    public IngredientEchelonneVue {
        composantes = List.copyOf(composantes);
    }
}
