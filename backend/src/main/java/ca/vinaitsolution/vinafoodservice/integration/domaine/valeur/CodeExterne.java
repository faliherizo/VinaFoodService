package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Code d'un objet dans le système comptable (centre de coûts, fournisseur, article) : lettres et chiffres ASCII, points, tirets,
 * soulignés et barres obliques, 1 à {@value #MAXIMUM} caractères, sans espace ni caractère de formule.
 */
public record CodeExterne(String valeur) {

    public static final int MAXIMUM = 40;
    public static final String INVALIDE = "integration.comptable.code-invalide";

    public CodeExterne {
        if (valeur == null || !valeur.matches("[A-Za-z0-9][A-Za-z0-9._/-]{0," + (MAXIMUM - 1) + "}")) {
            throw ValidationEchouee.surLeChamp("code", INVALIDE);
        }
    }
}
