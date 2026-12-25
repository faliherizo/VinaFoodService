package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Motif d'un avenant au bon envoyé (VF-92) : 1 à {@value #MAXIMUM} caractères, espaces de bord retirés. */
public record MotifAvenant(String valeur) {

    public static final int MAXIMUM = 500;
    public static final String CHAMP = "motif";
    public static final String INVALIDE = "approvisionnement.avenant.motif-invalide";

    /** @throws ValidationEchouee sur {@code motif} s'il manque, est blanc ou trop long */
    public MotifAvenant {
        if (valeur == null || valeur.isBlank() || valeur.strip().length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        valeur = valeur.strip();
    }
}
