package ca.vinaitsolution.vinafoodservice.production.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Écart toléré entre planifié et produit, en pourcentage entier de 0 à 100 ; au-delà, l'écart se motive (EF-27, EF-63). */
public record SeuilEcart(Integer pourcentage) {

    static final int MAXIMUM = 100;
    static final String INVALIDE = "production.parametres.seuil-invalide";

    public SeuilEcart {
        if (pourcentage == null || pourcentage < 0 || pourcentage > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("seuilEcartPourcentage", INVALIDE);
        }
    }
}
