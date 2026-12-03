package ca.vinaitsolution.vinafoodservice.organisation.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.CatalogueDisponibleVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeInstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;

import java.util.List;
import java.util.Optional;

/** Catalogues du tenant tenus par le module referentiel, vus depuis la structure organisationnelle. */
public interface CataloguesReferentiel {

    @ReferentielBorne
    List<CatalogueDisponibleVue> catalogues(LocataireId locataire);

    /** Le catalogue désigné, s'il existe dans le tenant (vérification directe, sans dépendre de la borne de la liste). */
    Optional<CatalogueDisponibleVue> catalogue(LocataireId locataire, CatalogueTypesId catalogue);

    /** Valeurs du catalogue désigné, retirées comprises ; vide s'il n'existe plus dans le tenant. */
    @ReferentielBorne
    List<TypeInstallationVue> valeurs(LocataireId locataire, CatalogueTypesId catalogue);
}
