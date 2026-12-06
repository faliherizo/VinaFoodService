package ca.vinaitsolution.vinafoodservice.menu.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.MetsVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.TypePlatId;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Mets du bottin vus du menu (couche anticorruption) : recettes ayant une version active, par nom. */
public interface MetsMenu {

    Page<MetsVue> mets(LocataireId locataire, Optional<TypePlatId> typePlat, Pagination pagination);

    /**
     * Mets actifs parmi ceux demandés (au plus les 500 mets d'un cycle), lus par leurs identifiants ; un mets absent du résultat est
     * inconnu, d'un autre tenant ou n'a plus de version active.
     */
    Map<RecetteId, MetsVue> actifs(LocataireId locataire, Set<RecetteId> recettes);
}
