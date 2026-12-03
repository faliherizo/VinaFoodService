package ca.vinaitsolution.vinafoodservice.locataire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nom de l'organisation cliente. */
public record NomLocataire(String valeur) {

    static final int LONGUEUR_MINIMALE = 2;
    static final int LONGUEUR_MAXIMALE = 150;
    static final String INVALIDE = "locataire.nom-invalide";

    public NomLocataire {
        if (valeur == null || valeur.strip().length() < LONGUEUR_MINIMALE || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("nom", INVALIDE);
        }
        valeur = valeur.strip();
    }
}
