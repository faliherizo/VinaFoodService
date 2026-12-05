package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.math.BigDecimal;
import java.util.List;

/**
 * Version lue, enrichie : rendement (EF-04), mise à l'échelle (EF-05) et allergènes calculés (EF-03, ADR 0113) de la composition
 * effective, après les substitutions choisies (EF-02).
 */
public record VersionRecetteVue(VersionLueVue lue, BigDecimal rendement, EchelleVue echelle, List<IngredientEchelonneVue> ingredients,
                                List<AllergeneRecetteVue> allergenes) {

    public VersionRecetteVue {
        ingredients = List.copyOf(ingredients);
        allergenes = List.copyOf(allergenes);
    }
}
