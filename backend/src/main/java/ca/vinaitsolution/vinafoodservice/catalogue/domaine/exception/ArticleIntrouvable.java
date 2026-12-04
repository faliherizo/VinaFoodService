package ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.RessourceIntrouvable;

/** Aucun article de cet identifiant pour la denrée : 404. */
public class ArticleIntrouvable extends RessourceIntrouvable {

    public static final String CODE = "catalogue.article.introuvable";

    public ArticleIntrouvable() {
        super(CODE);
    }
}
