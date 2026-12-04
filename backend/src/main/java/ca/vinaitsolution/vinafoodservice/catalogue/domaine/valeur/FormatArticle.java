package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

/** Format de vente d'un article, en texte libre du fournisseur (ex. « Caisse de 4 × 4,5 kg »). */
public record FormatArticle(String valeur) {

    static final int LONGUEUR_MAXIMALE = 100;
    static final String INVALIDE = "catalogue.article.format-invalide";

    public FormatArticle {
        valeur = TexteCourt.lire(valeur, LONGUEUR_MAXIMALE, "format", INVALIDE);
    }
}
