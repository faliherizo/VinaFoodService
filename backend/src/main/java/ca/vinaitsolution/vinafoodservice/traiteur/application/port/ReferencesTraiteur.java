package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ReferenceTraiteurVue;

import java.util.List;
import java.util.Optional;

/**
 * Référentiels du service de traiteur (couche anticorruption vers referentiel, ADR 0005) : les valeurs, retirées comprises, du
 * catalogue que le tenant a désigné pour un rôle ; vide si le rôle n'est pas désigné. Aucun type de traiteur n'est connu du logiciel.
 */
public interface ReferencesTraiteur {

    String ROLE_TYPES = "traiteur.types";
    /** Rôle sous lequel le catalogue désigne ses unités (ADR 0103) : l'unité principale d'une denrée en est une valeur. */
    String ROLE_UNITES = "catalogue.unites";

    @ReferentielBorne
    Optional<List<ReferenceTraiteurVue>> valeurs(LocataireId locataire, String role);
}
