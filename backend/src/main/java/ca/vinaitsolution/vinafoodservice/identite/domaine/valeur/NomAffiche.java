package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nom affiché de l'utilisateur (aucun autre renseignement personnel n'est conservé). */
public record NomAffiche(String valeur) {

    static final int LONGUEUR_MINIMALE = 2;
    static final int LONGUEUR_MAXIMALE = 150;
    static final String INVALIDE = "identite.utilisateur.nom-invalide";

    public NomAffiche {
        if (valeur == null || valeur.strip().length() < LONGUEUR_MINIMALE || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("nomAffiche", INVALIDE);
        }
        valeur = valeur.strip();
    }
}
