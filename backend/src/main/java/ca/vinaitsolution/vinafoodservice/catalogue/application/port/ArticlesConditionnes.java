package ca.vinaitsolution.vinafoodservice.catalogue.application.port;

import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleConditionneVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Port publié par le catalogue (VF-06, coût de revient) : les articles <strong>actifs</strong> de fournisseurs pour des denrées, avec
 * leur conditionnement. Une denrée retirée garde ses articles actifs ; un article retiré n'est jamais rendu.
 */
public interface ArticlesConditionnes {

    /** Triés par denrée, fournisseur puis code ; au plus {@link RepertoireDenrees#IDENTIFIANTS_MAX} denrées (une page de recettes). */
    List<ArticleConditionneVue> articlesDesDenrees(LocataireId locataire, Set<UUID> fournisseurs, Set<UUID> denrees);
}
