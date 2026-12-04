package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Un ingrédient du brouillon ne vaut plus au moment de l'activation : sa denrée a été retirée du catalogue, ou son unité n'est plus
 * convertible (ADR 0108) : 422.
 */
public class IngredientNonConforme extends RegleMetierViolee {

    public static final String DENREE_RETIREE = "recette.ingredient.denree-retiree";
    public static final String UNITE_SANS_CONVERSION = "recette.ingredient.unite-sans-conversion";

    private IngredientNonConforme(String code) {
        super(code);
    }

    public static IngredientNonConforme denreeRetiree() {
        return new IngredientNonConforme(DENREE_RETIREE);
    }

    public static IngredientNonConforme uniteSansConversion() {
        return new IngredientNonConforme(UNITE_SANS_CONVERSION);
    }
}
