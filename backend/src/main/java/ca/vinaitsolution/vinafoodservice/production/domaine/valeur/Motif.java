package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Motif d'un écart entre planifié et produit (EF-27, EF-63) ou d'une correction du registre des pertes : de 2 à 200 caractères
 * une fois les espaces de bord retirés.
 */
public record Motif(String valeur) {

    static final int MINIMUM = 2;
    static final int MAXIMUM = 200;

    public Motif {
        valeur = valeur == null ? "" : valeur.strip();
        if (valeur.length() < MINIMUM || valeur.length() > MAXIMUM) {
            throw new IllegalArgumentException("Motif hors bornes");
        }
    }

    /** @throws ValidationEchouee sur {@code champ}, avec {@code code}, si le motif est absent ou hors bornes */
    public static Motif lire(String saisie, String champ, String code) {
        String nettoye = saisie == null ? "" : saisie.strip();
        if (nettoye.length() < MINIMUM || nettoye.length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp(champ, code);
        }
        return new Motif(nettoye);
    }
}
