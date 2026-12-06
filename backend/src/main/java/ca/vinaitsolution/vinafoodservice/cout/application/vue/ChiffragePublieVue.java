package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Chiffrage détaillé publié d'une recette au site et à la date (VF-20) : nom, portions de base et ingrédients chiffrés dans leur
 * ordre.
 */
public record ChiffragePublieVue(UUID recetteId, String nom, int portionsBase, List<IngredientChiffreVue> ingredients) {

    public ChiffragePublieVue {
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(nom, "nom");
        ingredients = List.copyOf(ingredients);
    }

    /**
     * Ingrédient chiffré : denrée, son nom et son unité principale (absents si le catalogue ne la connaît plus), quantité pour les
     * portions de base dans l'unité principale (absente si l'unité ne se convertit pas) et coût par unité principale de l'offre
     * retenue (absent sans offre).
     */
    public record IngredientChiffreVue(UUID denreeId, Optional<String> nom, Optional<UUID> unitePrincipaleId,
                                       Optional<BigDecimal> quantite, Optional<BigDecimal> coutUnitaire) {

        public IngredientChiffreVue {
            Objects.requireNonNull(denreeId, "denreeId");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(unitePrincipaleId, "unitePrincipaleId");
            Objects.requireNonNull(quantite, "quantite");
            Objects.requireNonNull(coutUnitaire, "coutUnitaire");
        }
    }
}
