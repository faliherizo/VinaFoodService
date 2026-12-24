package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Motif du solde d'un reliquat (VF-91) : 1 à {@value #MAXIMUM} caractères, espaces de bord retirés. */
public record MotifSoldeReliquat(String valeur) {

    public static final int MAXIMUM = 500;
    public static final String CHAMP = "motif";
    public static final String INVALIDE = "approvisionnement.reception.motif-solde-invalide";

    /** @throws ValidationEchouee sur {@code motif} s'il manque, est blanc ou trop long */
    public MotifSoldeReliquat {
        if (valeur == null || valeur.isBlank() || valeur.strip().length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        valeur = valeur.strip();
    }
}
