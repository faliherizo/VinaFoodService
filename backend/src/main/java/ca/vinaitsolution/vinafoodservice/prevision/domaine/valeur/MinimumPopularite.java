package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

/** Services observés requis pour estimer une popularité : 1 à 60 (VF-17). */
public record MinimumPopularite(Integer valeur) {

    static final int MINIMUM = 1;
    static final int MAXIMUM = 60;
    static final String INVALIDE = "prevision.popularite.parametres.minimum-invalide";

    public MinimumPopularite {
        BornesEntieres.verifier(valeur, new BornesEntieres.Bornes(MINIMUM, MAXIMUM), "minimumObservations", INVALIDE);
    }
}
