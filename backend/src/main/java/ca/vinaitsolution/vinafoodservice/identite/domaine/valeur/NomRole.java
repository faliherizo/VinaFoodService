package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nom du rôle tel que le tenant le présente (ex. « Pharmacienne ATB »). */
public record NomRole(String valeur) {

    static final int LONGUEUR_MINIMALE = 2;
    static final int LONGUEUR_MAXIMALE = 100;
    static final String INVALIDE = "identite.role.nom-invalide";

    public NomRole {
        if (valeur == null || valeur.strip().length() < LONGUEUR_MINIMALE || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("nom", INVALIDE);
        }
        valeur = valeur.strip();
    }
}
