package ca.vinaitsolution.vinafoodservice.catalogue.application.vue;

import java.util.List;

/** Listes de choix du catalogue : catégories, unités, allergènes (catalogues désignés) et fournisseurs du tenant. */
public record ReferencesVue(List<ReferenceVue> categories, List<ReferenceVue> unites, List<ReferenceVue> allergenes,
                           List<FournisseurVue> fournisseurs) {

    public ReferencesVue {
        categories = List.copyOf(categories);
        unites = List.copyOf(unites);
        allergenes = List.copyOf(allergenes);
        fournisseurs = List.copyOf(fournisseurs);
    }
}
