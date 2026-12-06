package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Numéro du bon de livraison remis par le livreur (EF-41) : de 1 à {@value #MAXIMUM} caractères, espaces de bord retirés. */
public record BonLivraison(String numero) {

    public static final int MAXIMUM = 40;
    public static final String INVALIDE = "approvisionnement.reception.bon-livraison-invalide";

    public BonLivraison {
        if (numero == null || numero.isBlank() || numero.strip().length() > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("numeroBonLivraison", INVALIDE);
        }
        numero = numero.strip();
    }
}
