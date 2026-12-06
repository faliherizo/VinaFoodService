package ca.vinaitsolution.vinafoodservice.menu.application.vue;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Mets chiffré vu de la simulation (VF-20) : nom et ingrédients pour une portion — denrée, son nom et son unité principale (absents
 * si le catalogue ne la connaît plus), quantité par portion dans l'unité principale (absente si inconvertible) et coût unitaire de
 * l'offre retenue au site (absent sans offre).
 */
public record MetsChiffreVue(UUID recetteId, String nom, List<Ingredient> ingredients) {

    public MetsChiffreVue {
        Objects.requireNonNull(recetteId, "recetteId");
        Objects.requireNonNull(nom, "nom");
        ingredients = List.copyOf(ingredients);
    }

    /** Ingrédient par portion. */
    public record Ingredient(UUID denreeId, Optional<String> nom, Optional<UUID> unitePrincipaleId, Optional<BigDecimal> quantiteParPortion,
                             Optional<BigDecimal> coutUnitaire) {

        public Ingredient {
            Objects.requireNonNull(denreeId, "denreeId");
            Objects.requireNonNull(nom, "nom");
            Objects.requireNonNull(unitePrincipaleId, "unitePrincipaleId");
            Objects.requireNonNull(quantiteParPortion, "quantiteParPortion");
            Objects.requireNonNull(coutUnitaire, "coutUnitaire");
        }
    }
}
