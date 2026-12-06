package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Numéro de l'avis de livraison donné par le fournisseur, clé d'idempotence : 1 à {@value #MAXIMUM} caractères imprimables. */
public record NumeroAvis(String valeur) {

    public static final int MAXIMUM = 40;
    public static final String INVALIDE = "integration.echanges.avis-numero-invalide";

    public NumeroAvis {
        if (valeur == null || !valeur.matches("[A-Za-z0-9][A-Za-z0-9._/-]{0,39}")) {
            throw ValidationEchouee.surLeChamp("numeroAvis", INVALIDE);
        }
    }
}
