package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nom commercial d'une offre, saisi par l'opératrice. */
public record NomOffre(String valeur) {

    static final int LONGUEUR_MINIMALE = 2;
    static final int LONGUEUR_MAXIMALE = 150;
    static final String INVALIDE = "locataire.offre.nom-invalide";

    public NomOffre {
        if (valeur == null || valeur.strip().length() < LONGUEUR_MINIMALE || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("nom", INVALIDE);
        }
        valeur = valeur.strip();
    }
}
