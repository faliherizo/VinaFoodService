package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

/** Source déclarée des valeurs nutritives (ex. « Fichier canadien sur les éléments nutritifs », « étiquette du fournisseur »). */
public record SourceValeurs(String valeur) {

    static final int LONGUEUR_MAXIMALE = 200;
    static final String INVALIDE = "catalogue.nutrition.source-invalide";

    public SourceValeurs {
        valeur = TexteCourt.lire(valeur, LONGUEUR_MAXIMALE, "source", INVALIDE);
    }
}
