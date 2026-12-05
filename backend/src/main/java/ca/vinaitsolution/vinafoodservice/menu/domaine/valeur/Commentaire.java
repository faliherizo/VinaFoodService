package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Commentaire de la gestion de contrats qui retourne un cycle : 1 à {@value #LONGUEUR_MAXIMALE} caractères. */
public record Commentaire(String valeur) {

    static final int LONGUEUR_MAXIMALE = 2_000;
    static final String INVALIDE = "menu.cycle.commentaire-invalide";

    public Commentaire {
        if (valeur == null || valeur.isBlank() || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("commentaire", INVALIDE);
        }
        valeur = valeur.strip();
    }
}
