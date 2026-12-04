package ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/**
 * Le fournisseur a déjà un article actif de ce code produit dans le catalogue du tenant : un même produit du fournisseur ne désigne
 * qu'une denrée, sinon ses listes de prix (VF-03) seraient ambiguës : 409.
 */
public class ArticleDejaReference extends ConflitMetier {

    public static final String CODE = "catalogue.article.deja-reference";

    public ArticleDejaReference() {
        super(CODE);
    }
}
