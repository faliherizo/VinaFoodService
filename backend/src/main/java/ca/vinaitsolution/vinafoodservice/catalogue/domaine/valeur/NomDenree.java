package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Nom d'une denrée (ex. « Poitrine de poulet désossée »). */
public record NomDenree(String valeur) {

    static final int LONGUEUR_MINIMALE = 2;
    static final int LONGUEUR_MAXIMALE = 150;
    static final String INVALIDE = "catalogue.denree.nom-invalide";

    public NomDenree {
        if (valeur == null || valeur.strip().length() < LONGUEUR_MINIMALE || valeur.length() > LONGUEUR_MAXIMALE) {
            throw ValidationEchouee.surLeChamp("nom", INVALIDE);
        }
        valeur = valeur.strip();
    }
}
