package ca.vinaitsolution.vinafoodservice.recette.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.recette.application.vue.CompositionRecetteVue;

import java.util.Optional;
import java.util.UUID;

/**
 * Port publié par le bottin (VF-06) : la composition <strong>prévue</strong> de la version active des recettes, telle que le coût de
 * revient la chiffre — portions de base et ingrédients dans l'unité saisie. Une recette sans version active n'est pas rendue.
 */
public interface CompositionsRecettes {

    /** Triées par nom normalisé puis identifiant ; filtre facultatif par type de plat, appliqué en base. */
    Page<CompositionRecetteVue> actives(LocataireId locataire, Optional<UUID> typePlat, Pagination pagination);
}
