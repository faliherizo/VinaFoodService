package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Variante servie demandée au bottin (VF-89, ADR 0204) : la recette et la denrée retenue par rang d'ingrédient (à partir de 1 ; aucun
 * choix : la composition prévue).
 */
public record DemandeVarianteVue(UUID recette, Map<Integer, UUID> choix) {

    public DemandeVarianteVue {
        Objects.requireNonNull(recette, "recette");
        choix = Map.copyOf(choix);
    }
}
