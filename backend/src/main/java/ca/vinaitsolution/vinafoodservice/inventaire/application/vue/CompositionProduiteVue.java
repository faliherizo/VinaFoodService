package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.UniteId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/** Composition prévue de la version active d'une recette : portions de base et ingrédients dans l'unité saisie (ADR 0131). */
public record CompositionProduiteVue(int portionsBase, List<Ingredient> ingredients) {

    /** Denrée, quantité pour les portions de base, unité saisie. */
    public record Ingredient(DenreeId denree, BigDecimal quantite, UniteId unite) {

        public Ingredient {
            Objects.requireNonNull(denree, "denree");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(unite, "unite");
        }
    }

    public CompositionProduiteVue {
        ingredients = List.copyOf(ingredients);
    }
}
