package ca.vinaitsolution.vinafoodservice.traiteur.domaine.valeur;

import java.util.List;

/** Ce que le chef s'engage à servir : de 1 à {@value #ARTICLES_MAX} articles, dans l'ordre saisi. */
public record Proposition(List<ArticlePropose> articles) {

    public static final int ARTICLES_MAX = 30;

    public Proposition {
        articles = List.copyOf(articles);
        if (articles.isEmpty() || articles.size() > ARTICLES_MAX) {
            throw new IllegalArgumentException("Proposition vide ou trop longue");
        }
    }
}
