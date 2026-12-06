package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Motif d'un refus ou d'un écart à la réception : de 1 à {@value #LONGUEUR_MAX} caractères, espaces de bord retirés. */
public record Motif(String valeur) {

    public static final int LONGUEUR_MAX = 500;
    public static final String MOTIF_INVALIDE = "finance.transfert.motif-invalide";

    /** @throws ValidationEchouee sur {@code motif} si le texte est vide ou trop long */
    public Motif {
        valeur = valeur == null ? "" : valeur.strip();
        if (valeur.isEmpty() || valeur.length() > LONGUEUR_MAX) {
            throw ValidationEchouee.surLeChamp("motif", MOTIF_INVALIDE);
        }
    }
}
