package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Seuil d'écart du tenant, en % du théorique (1 à 100) : au-delà, un compte est à confirmer (EF-63). Par défaut 10 %. */
public record SeuilEcart(int pourcentage) {

    public static final SeuilEcart PAR_DEFAUT = new SeuilEcart(10);
    public static final String SEUIL_INVALIDE = "inventaire.seuil.invalide";
    static final int MAXIMUM = 100;

    /** @throws ValidationEchouee sur {@code seuilEcart} hors de 1 à 100 */
    public SeuilEcart {
        if (pourcentage < 1 || pourcentage > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("seuilEcart", SEUIL_INVALIDE);
        }
    }
}
