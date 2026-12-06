package ca.vinaitsolution.vinafoodservice.traiteur.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.MetsTraiteurVue;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Mets du bottin vus du service de traiteur (couche anticorruption vers recette) : recettes ayant une version active. */
public interface MetsTraiteur {

    /** Mets actifs, par nom. */
    Page<MetsTraiteurVue> actifs(LocataireId locataire, Pagination pagination);

    /** Mets actifs parmi ceux demandés (au plus 30) ; un mets absent est inconnu, d'un autre tenant ou sans version active. */
    Map<UUID, MetsTraiteurVue> parIdentifiants(LocataireId locataire, Set<UUID> recettes);
}
