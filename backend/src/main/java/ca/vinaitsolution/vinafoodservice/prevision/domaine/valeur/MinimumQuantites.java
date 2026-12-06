package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

/** Services observés requis avant de retenir la consommation par convive : 1 à 60 (VF-18). */
public record MinimumQuantites(Integer valeur) {

    static final int MINIMUM = 1;
    static final int MAXIMUM = 60;
    static final String INVALIDE = "prevision.quantites.parametres.minimum-invalide";

    public MinimumQuantites {
        BornesEntieres.verifier(valeur, new BornesEntieres.Bornes(MINIMUM, MAXIMUM), "minimumObservations", INVALIDE);
    }
}
