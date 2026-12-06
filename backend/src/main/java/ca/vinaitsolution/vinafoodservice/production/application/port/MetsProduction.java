package ca.vinaitsolution.vinafoodservice.production.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.vue.MetsProductionVue;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.RecetteId;

import java.util.Map;
import java.util.Set;

/** Mets du bottin vus de la production (couche anticorruption vers recette) : recettes ayant une version active. */
public interface MetsProduction {

    /** Mets actifs, par nom. */
    Page<MetsProductionVue> actifs(LocataireId locataire, Pagination pagination);

    /** Mets actifs parmi ceux demandés (au plus 30) ; un mets absent est inconnu, d'un autre tenant ou sans version active. */
    Map<RecetteId, MetsProductionVue> parIdentifiants(LocataireId locataire, Set<RecetteId> recettes);
}
