package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Motif d'une demande de crédit ou de charge, ou du refus que le fournisseur lui oppose : de 1 à {@value #LONGUEUR_MAX} caractères,
 * espaces de bord retirés.
 */
public record Justification(String valeur) {

    public static final int LONGUEUR_MAX = 500;
    public static final String INVALIDE = "finance.demande.motif-invalide";

    /** @throws ValidationEchouee sur {@code motif} si le texte est vide ou trop long */
    public Justification {
        valeur = valeur == null ? "" : valeur.strip();
        if (valeur.isEmpty() || valeur.length() > LONGUEUR_MAX) {
            throw ValidationEchouee.surLeChamp("motif", INVALIDE);
        }
    }
}
