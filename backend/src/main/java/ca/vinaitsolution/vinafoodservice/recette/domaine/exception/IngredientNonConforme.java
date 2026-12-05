package ca.vinaitsolution.vinafoodservice.recette.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RegleMetierViolee;

/**
 * Un ingrédient du brouillon ne vaut plus au moment de l'activation : sa denrée a été retirée du catalogue, ou son unité n'est plus
 * convertible (ADR 0108) ; ou un substitut (EF-02) a été retiré, n'est plus convertible, ou n'est plus de la catégorie de la denrée
 * prévue : 422.
 */
public class IngredientNonConforme extends RegleMetierViolee {

    public static final String DENREE_RETIREE = "recette.ingredient.denree-retiree";
    public static final String UNITE_SANS_CONVERSION = "recette.ingredient.unite-sans-conversion";
    public static final String SUBSTITUT_RETIRE = "recette.substitut.denree-retiree";
    public static final String SUBSTITUT_SANS_CONVERSION = "recette.substitut.unite-sans-conversion";
    public static final String SUBSTITUT_AUTRE_CATEGORIE = "recette.substitut.categorie-differente";

    private IngredientNonConforme(String code) {
        super(code);
    }

    public static IngredientNonConforme denreeRetiree() {
        return new IngredientNonConforme(DENREE_RETIREE);
    }

    public static IngredientNonConforme uniteSansConversion() {
        return new IngredientNonConforme(UNITE_SANS_CONVERSION);
    }

    public static IngredientNonConforme substitutRetire() {
        return new IngredientNonConforme(SUBSTITUT_RETIRE);
    }

    public static IngredientNonConforme substitutSansConversion() {
        return new IngredientNonConforme(SUBSTITUT_SANS_CONVERSION);
    }

    public static IngredientNonConforme substitutAutreCategorie() {
        return new IngredientNonConforme(SUBSTITUT_AUTRE_CATEGORIE);
    }
}
