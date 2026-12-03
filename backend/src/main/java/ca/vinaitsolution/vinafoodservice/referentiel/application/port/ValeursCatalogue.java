package ca.vinaitsolution.vinafoodservice.referentiel.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;

import java.util.List;
import java.util.Optional;

/**
 * Port publié aux autres modules : les catalogues du tenant et les valeurs de l'un d'eux, désigné par son identifiant (UUID
 * textuel) — jamais par un code figé : c'est le tenant qui désigne le catalogue qu'un module emploie. Vigueur évaluée au jour
 * de l'horloge ; vide si l'identifiant ne désigne aucun catalogue du tenant.
 */
public interface ValeursCatalogue {

    @ReferentielBorne
    List<CatalogueVue> catalogues(LocataireId locataire);

    /** Le catalogue de cet identifiant (UUID textuel) dans le tenant, quel que soit le nombre de catalogues. */
    Optional<CatalogueVue> catalogue(LocataireId locataire, String catalogueId);

    @ReferentielBorne
    List<ValeurCatalogueVue> valeurs(LocataireId locataire, String catalogueId);

    /**
     * Valeur cible de la correspondance en vigueur ce jour pour ce code d'un système source, dans le catalogue de cet
     * identifiant (MT-04, règle 7) : vide si rien ne correspond, jamais d'erreur — l'appelant décide de l'exception.
     */
    Optional<ValeurCatalogueVue> resoudre(LocataireId locataire, String catalogueId, String systemeSource, String codeSource);
}
