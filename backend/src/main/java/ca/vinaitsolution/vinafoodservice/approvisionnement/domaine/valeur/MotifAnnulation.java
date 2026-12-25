package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Motif de l'annulation d'une commande (VF-92) : 1 à {@value #MAXIMUM} caractères, espaces de bord retirés. */
public record MotifAnnulation(String valeur) {

    public static final int MAXIMUM = 500;
    public static final String CHAMP = "motif";
    public static final String INVALIDE = "approvisionnement.commande.motif-annulation-invalide";

    /** @throws ValidationEchouee sur {@code motif} s'il manque, est blanc ou trop long */
    public MotifAnnulation {
        if (valeur == null || valeur.isBlank() || valeur.strip().length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        valeur = valeur.strip();
    }
}
