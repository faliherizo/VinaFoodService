package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Raison d'une destruction, consignée dans l'attestation : de 10 à 500 caractères. */
public record MotifDestruction(String texte) {

    static final int LONGUEUR_MINIMALE = 10;
    static final int LONGUEUR_MAXIMALE = 500;
    static final String INVALIDE = "locataire.motif-invalide";

    public MotifDestruction {
        if (texte == null || texte.strip().length() < LONGUEUR_MINIMALE || texte.strip().length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("motif", INVALIDE);
        }
        texte = texte.strip();
    }
}
