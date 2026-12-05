package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.List;

/** Listes de choix du bottin : types de plat, modes de cuisson, ustensiles, unités, allergènes et catégories de denrées du tenant. */
public record ReferencesRecetteVue(List<ReferenceRecetteVue> typesPlat, List<ReferenceRecetteVue> modesCuisson,
                                   List<ReferenceRecetteVue> ustensiles, List<ReferenceRecetteVue> unites,
                                   List<ReferenceRecetteVue> allergenes, List<ReferenceRecetteVue> categories) {

    public ReferencesRecetteVue {
        typesPlat = List.copyOf(typesPlat);
        modesCuisson = List.copyOf(modesCuisson);
        ustensiles = List.copyOf(ustensiles);
        unites = List.copyOf(unites);
        allergenes = List.copyOf(allergenes);
        categories = List.copyOf(categories);
    }
}
