package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/** Code produit du fournisseur (VF-02) tel qu'il circule dans un échange : 1 à {@value #MAXIMUM} caractères imprimables. */
public record CodeProduit(String valeur) {

    public static final int MAXIMUM = 40;
    public static final String INVALIDE = "integration.echanges.code-produit-invalide";

    public CodeProduit {
        if (valeur == null || valeur.isBlank() || valeur.length() > MAXIMUM || !valeur.chars().allMatch(c -> c >= 0x20 && c != 0x7f)) {
            throw ValidationEchouee.surLeChamp("codeProduit", INVALIDE);
        }
    }
}
