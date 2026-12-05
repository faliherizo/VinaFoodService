package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/** Recette active à chiffrer, vue du coût (couche anticorruption) : version, portions de base et ingrédients prévus. */
public record CompositionVue(UUID recetteId, String nom, UUID typePlatId, int version, int portionsBase, List<Ingredient> ingredients) {

    /** Ingrédient prévu : rang, denrée, quantité pour les portions de base et unité de la recette. */
    public record Ingredient(int rang, UUID denreeId, BigDecimal quantite, UUID uniteId) {
    }

    public CompositionVue {
        ingredients = List.copyOf(ingredients);
    }
}
