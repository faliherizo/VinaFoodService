package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.List;
import java.util.UUID;

/** Recette et composition prévue de sa version active (VF-06) : numéro de version, portions de base et ingrédients dans l'ordre. */
public record CompositionRecetteVue(UUID id, String nom, UUID typePlatId, int version, int portionsBase,
                                    List<LigneCompositionVue> lignes) {

    public CompositionRecetteVue {
        lignes = List.copyOf(lignes);
    }
}
