package ca.vinaitsolution.vinafoodservice.recette.domaine.service;

import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.CauseExclusion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.IngredientExclu;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.IngredientNutritif;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NutrimentCalcule;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.NutritionCalculee;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.Portions;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.UniteId;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.ValeursDenree;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Valeur nutritive par portion d'un contenu (ADR 0118) : pour chaque nutriment, Σ valeur × masse ÷ base (100 g ou masse de la
 * portion déclarée), divisée par les portions de base et arrondie une seule fois au millième. Ce qui ne peut pas être pesé ou n'est
 * pas déclaré est nommé, jamais compté à 0.
 */
public final class CalculNutrition {

    static final int ECHELLE = 3;

    private CalculNutrition() {
    }

    /** Un ingrédient pesé : grammes de l'ingrédient par unité de base de ses valeurs (100 g ou une portion). */
    private record Apport(IngredientNutritif ingredient, BigDecimal rapport) {
    }

    /** @param ordre codes des nutriments dans l'ordre de l'étiquette ; un nutriment qu'aucune denrée ne déclare est omis */
    public static NutritionCalculee calculer(List<IngredientNutritif> ingredients, UniteId gramme, Portions portionsBase,
                                             List<String> ordre) {
        List<Apport> apports = new ArrayList<>();
        List<IngredientExclu> exclus = new ArrayList<>();
        for (IngredientNutritif ingredient : ingredients) {
            rapport(ingredient, gramme).ifPresentOrElse(rapport -> apports.add(new Apport(ingredient, rapport)),
                    () -> exclus.add(new IngredientExclu(ingredient.rang(), ingredient.denree().nom(), cause(ingredient))));
        }
        BigDecimal portions = BigDecimal.valueOf(portionsBase.valeur());
        List<NutrimentCalcule> nutriments = ordre.stream().filter(nutriment -> estDeclare(ingredients, nutriment))
                .map(nutriment -> total(nutriment, ingredients, apports, portions)).toList();
        return new NutritionCalculee(nutriments, exclus);
    }

    private static Optional<BigDecimal> rapport(IngredientNutritif ingredient, UniteId gramme) {
        return ingredient.denree().valeurs().flatMap(valeurs -> base(valeurs, ingredient, gramme))
                .flatMap(base -> ingredient.denree().masse(ingredient.quantite(), gramme)
                        .map(masse -> masse.divide(base, MathContext.DECIMAL64)));
    }

    private static Optional<BigDecimal> base(ValeursDenree valeurs, IngredientNutritif ingredient, UniteId gramme) {
        return valeurs.portion().map(portion -> ingredient.denree().masse(portion, gramme)).orElse(Optional.of(ValeursDenree.CENT_GRAMMES));
    }

    private static CauseExclusion cause(IngredientNutritif ingredient) {
        return ingredient.denree().valeurs().isEmpty() ? CauseExclusion.VALEURS_ABSENTES : CauseExclusion.MASSE_INCONNUE;
    }

    private static boolean estDeclare(List<IngredientNutritif> ingredients, String nutriment) {
        return ingredients.stream().anyMatch(ingredient -> quantites(ingredient).containsKey(nutriment));
    }

    private static NutrimentCalcule total(String nutriment, List<IngredientNutritif> ingredients, List<Apport> apports,
                                          BigDecimal portions) {
        Map<Integer, BigDecimal> contributions = apports.stream().filter(apport -> quantites(apport.ingredient()).containsKey(nutriment))
                .collect(Collectors.toMap(apport -> apport.ingredient().rang(),
                        apport -> quantites(apport.ingredient()).get(nutriment).multiply(apport.rapport()), BigDecimal::add));
        Set<String> manquantes = ingredients.stream().filter(ingredient -> !contributions.containsKey(ingredient.rang()))
                .map(ingredient -> ingredient.denree().nom()).collect(Collectors.toCollection(LinkedHashSet::new));
        BigDecimal somme = contributions.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return new NutrimentCalcule(nutriment, somme.divide(portions, ECHELLE, RoundingMode.HALF_UP), manquantes.isEmpty(),
                List.copyOf(manquantes));
    }

    private static Map<String, BigDecimal> quantites(IngredientNutritif ingredient) {
        return ingredient.denree().valeurs().map(ValeursDenree::quantites).orElseGet(Map::of);
    }
}
