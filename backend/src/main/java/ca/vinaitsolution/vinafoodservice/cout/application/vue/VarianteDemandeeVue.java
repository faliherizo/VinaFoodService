package ca.vinaitsolution.vinafoodservice.cout.application.vue;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Variante servie à chiffrer (VF-89, ADR 0204) : la recette et la denrée retenue par rang d'ingrédient, appliquées à la version active
 * (aucun choix : la composition prévue).
 */
public record VarianteDemandeeVue(UUID recette, Map<Integer, UUID> choix) {

    public VarianteDemandeeVue {
        Objects.requireNonNull(recette, "recette");
        choix = Map.copyOf(choix);
    }
}
