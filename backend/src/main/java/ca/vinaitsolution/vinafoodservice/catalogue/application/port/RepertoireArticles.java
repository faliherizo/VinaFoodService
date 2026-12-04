package ca.vinaitsolution.vinafoodservice.catalogue.application.port;

import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.ArticleRepertorieVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.Set;

/**
 * Port publié par le catalogue (VF-03) : les articles <strong>actifs</strong> d'un fournisseur, d'une denrée active, désignés par
 * leurs codes produit (une liste de prix, un prix convenu). Un code inconnu, retiré ou d'un autre fournisseur ne rend rien.
 */
public interface RepertoireArticles {

    /** Au plus un article par code (unicité du produit actif d'un fournisseur, VF-02) ; {@code fournisseurId} : UUID textuel. */
    List<ArticleRepertorieVue> articlesActifs(LocataireId locataire, String fournisseurId, Set<String> codesProduit);
}
