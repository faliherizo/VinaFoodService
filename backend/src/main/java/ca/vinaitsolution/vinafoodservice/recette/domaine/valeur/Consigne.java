package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

/** Consigne de maintien de la qualité (EF-03), ex. « Garder à 60 °C ou plus » : 1 à 500 caractères. */
public record Consigne(String valeur) {

    static final String INVALIDE = "recette.consigne.invalide";
    private static final Textes.Bornes BORNES = new Textes.Bornes(1, 500);

    public Consigne {
        valeur = Textes.lire(valeur, BORNES, "consigneMaintien", INVALIDE);
    }
}
