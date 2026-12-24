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

    /**
     * Triés par denrée et fournisseur (octets non signés de leurs identifiants), puis par code ; lus par lots, sans borne sur le nombre de
     * denrées ni de fournisseurs demandés (VF-87).
     */
    List<ArticleConditionneVue> articlesDesDenrees(LocataireId locataire, Set<UUID> fournisseurs, Set<UUID> denrees);
}
