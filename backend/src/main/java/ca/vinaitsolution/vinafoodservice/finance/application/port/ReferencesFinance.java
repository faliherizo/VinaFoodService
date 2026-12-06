package ca.vinaitsolution.vinafoodservice.finance.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.application.vue.ReferenceFinanceVue;

import java.util.List;
import java.util.Optional;

/**
 * Référentiels utiles à la finance (couche anticorruption vers referentiel, ADR 0005) : les valeurs, retirées comprises, du catalogue
 * que le tenant a désigné pour chaque rôle ; vide si le rôle n'est pas désigné. Aucun nom de catalogue n'est connu du logiciel.
 */
public interface ReferencesFinance {

    /** Rôle du catalogue des types de charges internes (référentiels dynamiques : {@code type-charge-interne}). */
    String ROLE_TYPES_CHARGE = "finance.types-charge-interne";
    /** Rôle sous lequel le catalogue désigne ses unités (ADR 0103). */
    String ROLE_UNITES = "catalogue.unites";

    @ReferentielBorne
    Optional<List<ReferenceFinanceVue>> valeurs(LocataireId locataire, String role);
}
