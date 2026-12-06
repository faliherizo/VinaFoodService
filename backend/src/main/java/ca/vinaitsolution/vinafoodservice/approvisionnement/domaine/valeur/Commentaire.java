package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Commentaire du retour d'une commande au chef : de 1 à {@value #MAXIMUM} caractères. */
public record Commentaire(String valeur) {

    public static final int MAXIMUM = 2_000;
    public static final String INVALIDE = "approvisionnement.commande.commentaire-invalide";

    public Commentaire {
        if (valeur == null || valeur.isBlank() || valeur.length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("commentaire", INVALIDE);
        }
    }
}
