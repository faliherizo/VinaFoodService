package ca.vinaitsolution.vinafoodservice.recette.application.service;

import ca.vinaitsolution.vinafoodservice.recette.application.vue.DenreeIngredientVue;
import ca.vinaitsolution.vinafoodservice.recette.domaine.service.CalculAllergenes;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.AllergeneCalcule;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.DenreeId;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Allergènes calculés d'une liste d'ingrédients à partir des denrées lues au catalogue (ADR 0113). */
public final class AllergenesRecette {

    private AllergenesRecette() {
    }

    public static List<AllergeneCalcule> calculer(List<UUID> ingredients, Map<UUID, DenreeIngredientVue> denrees) {
        return CalculAllergenes.calculer(ingredients.stream().map(DenreeId::new).toList(), denrees.values().stream()
                .collect(Collectors.toMap(denree -> new DenreeId(denree.id()), DenreeIngredientVue::allergenes)));
    }
}
