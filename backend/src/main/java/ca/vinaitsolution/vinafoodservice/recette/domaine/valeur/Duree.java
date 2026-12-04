package ca.vinaitsolution.vinafoodservice.recette.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Durée en minutes entières, de 0 à {@value #MAXIMUM} (une journée) : préparation, cuisson, maintien. */
public record Duree(int minutes) {

    public static final int MAXIMUM = 1_440;
    static final String INVALIDE = "recette.duree.invalide";

    public Duree {
        if (minutes < 0 || minutes > MAXIMUM) {
            throw new IllegalArgumentException("Durée hors bornes");
        }
    }

    /** @throws ValidationEchouee sur {@code champ} si la durée saisie est hors bornes */
    public static Duree lire(int saisie, String champ) {
        if (saisie < 0 || saisie > MAXIMUM) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
        return new Duree(saisie);
    }
}
