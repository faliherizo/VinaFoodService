package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.util.List;

/**
 * Référentiels d'un site pour la production : types de repas, catégories et causes de pertes, unités, lieux de stockage ; et les
 * rôles que le tenant n'a pas encore désignés.
 */
public record ReferencesProductionVue(List<ReferenceProductionVue> typesRepas, List<ReferenceProductionVue> categoriesPerte,
                                      List<ReferenceProductionVue> causesPerte, List<ReferenceProductionVue> unites,
                                      List<LieuProductionVue> lieux, List<String> cataloguesManquants) {

    public ReferencesProductionVue {
        typesRepas = List.copyOf(typesRepas);
        categoriesPerte = List.copyOf(categoriesPerte);
        causesPerte = List.copyOf(causesPerte);
        unites = List.copyOf(unites);
        lieux = List.copyOf(lieux);
        cataloguesManquants = List.copyOf(cataloguesManquants);
    }
}
