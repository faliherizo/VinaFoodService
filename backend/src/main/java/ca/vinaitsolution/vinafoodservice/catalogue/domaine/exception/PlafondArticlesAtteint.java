package ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ConflitMetier;

/** La denrée a déjà le nombre maximal d'articles, retirés compris (la fiche reste bornée) : 409. */
public class PlafondArticlesAtteint extends ConflitMetier {

    public static final String CODE = "catalogue.article.trop-nombreux";

    public PlafondArticlesAtteint() {
        super(CODE);
    }
}
