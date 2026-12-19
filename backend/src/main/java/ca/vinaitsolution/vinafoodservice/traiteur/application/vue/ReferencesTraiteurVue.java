package ca.vinaitsolution.vinafoodservice.traiteur.application.vue;

import java.util.List;

/**
 * Référentiels d'une demande : types de service et unités (valeurs retirées comprises) des catalogues désignés, sites ouverts de la
 * portée, délai minimal du tenant, activation de l'avis au résident par courriel (ADR 0171) et rôles non désignés.
 */
public record ReferencesTraiteurVue(List<ReferenceTraiteurVue> typesTraiteur, List<ReferenceTraiteurVue> unites,
                                    List<SiteTraiteurVue> sites, int delaiMinimalHeures, boolean avisCourrielResident,
                                    List<String> cataloguesManquants) {

    public ReferencesTraiteurVue {
        typesTraiteur = List.copyOf(typesTraiteur);
        unites = List.copyOf(unites);
        sites = List.copyOf(sites);
        cataloguesManquants = List.copyOf(cataloguesManquants);
    }
}
