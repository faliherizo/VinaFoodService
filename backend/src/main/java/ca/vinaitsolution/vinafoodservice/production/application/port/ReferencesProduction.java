package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.ReferenceProductionVue;

import java.util.List;
import java.util.Optional;

/**
 * Référentiels utiles à la production (couche anticorruption vers referentiel, ADR 0005) : les valeurs, retirées comprises, du
 * catalogue que le tenant a désigné pour chaque rôle ; vide si le rôle n'est pas désigné. Aucun nom de catalogue n'est connu du
 * logiciel.
 */
public interface ReferencesProduction {

    String ROLE_REPAS = "production.types-repas";
    String ROLE_CATEGORIES = "production.categories-perte";
    String ROLE_CAUSES = "production.causes-perte";
    /** Rôle sous lequel le catalogue désigne ses unités (ADR 0103) : l'unité principale d'une denrée en est une valeur. */
    String ROLE_UNITES = "catalogue.unites";

    @ReferentielBorne
    Optional<List<ReferenceProductionVue>> valeurs(LocataireId locataire, String role);
}
