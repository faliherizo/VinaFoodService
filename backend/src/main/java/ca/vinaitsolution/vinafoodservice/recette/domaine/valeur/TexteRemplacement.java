package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

/**
 * Texte de remplacement d'une photographie (WCAG 1.1.1) : obligatoire, il décrit la présentation attendue (ex. « Sauté dressé
 * sur riz, garni de coriandre »). De 1 à 250 caractères, sans caractère de contrôle, rendu sans espaces de bord.
 */
public record TexteRemplacement(String valeur) {

    public static final String CHAMP = "texteRemplacement";
    public static final String INVALIDE = "recette.photo.texte-invalide";
    private static final Textes.Bornes BORNES = new Textes.Bornes(1, 250);

    public TexteRemplacement {
        valeur = Textes.lire(valeur, BORNES, CHAMP, INVALIDE);
    }
}
