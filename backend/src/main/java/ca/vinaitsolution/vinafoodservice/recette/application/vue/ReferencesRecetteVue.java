package ca.vinaitsolution.vinafoodservice.recette.application.vue;

import java.util.List;

/** Listes de choix du bottin : types de plat, modes de cuisson, ustensiles, unités et allergènes du tenant. */
public record ReferencesRecetteVue(List<ReferenceRecetteVue> typesPlat, List<ReferenceRecetteVue> modesCuisson,
                                   List<ReferenceRecetteVue> ustensiles, List<ReferenceRecetteVue> unites,
                                   List<ReferenceRecetteVue> allergenes) {

    public ReferencesRecetteVue {
        typesPlat = List.copyOf(typesPlat);
        modesCuisson = List.copyOf(modesCuisson);
        ustensiles = List.copyOf(ustensiles);
        unites = List.copyOf(unites);
        allergenes = List.copyOf(allergenes);
    }
}
