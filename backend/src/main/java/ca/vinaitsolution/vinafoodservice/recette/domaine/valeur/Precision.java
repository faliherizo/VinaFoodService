package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

/** Précision d'un ingrédient (« en dés », « fondu ») : 1 à 100 caractères. */
public record Precision(String valeur) {

    static final String INVALIDE = "recette.ingredient.precision-invalide";
    private static final Textes.Bornes BORNES = new Textes.Bornes(1, 100);

    public Precision {
        valeur = Textes.lire(valeur, BORNES, "ingredients", INVALIDE);
    }
}
