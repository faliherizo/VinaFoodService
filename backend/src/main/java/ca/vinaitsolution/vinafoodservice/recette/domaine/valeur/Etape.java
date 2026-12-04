package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

/** Étape de préparation (EF-03) : 1 à 1 000 caractères ; son numéro est son rang dans la version. */
public record Etape(String texte) {

    static final String INVALIDE = "recette.etape.texte-invalide";
    private static final Textes.Bornes BORNES = new Textes.Bornes(1, 1_000);

    public Etape {
        texte = Textes.lire(texte, BORNES, "etapes", INVALIDE);
    }
}
