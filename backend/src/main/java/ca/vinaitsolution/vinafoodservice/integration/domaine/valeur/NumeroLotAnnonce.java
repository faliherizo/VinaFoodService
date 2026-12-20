package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Numéro de lot qu'un fournisseur annonce pour un article de son avis de livraison (VF-53, EF-41) : 1 à {@value #MAXIMUM} caractères,
 * lettres et chiffres ASCII, espace, point, soulignement, barre oblique et trait d'union, commençant par une lettre ou un chiffre. Il
 * est proposé à la réception, jamais interprété.
 */
public record NumeroLotAnnonce(String valeur) {

    public static final int MAXIMUM = 40;
    public static final String INVALIDE = "integration.echanges.avis-lot-invalide";
    private static final Pattern FORME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9 ._/-]{0," + (MAXIMUM - 1) + "}");

    public NumeroLotAnnonce {
        if (valeur == null || !FORME.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("lot", INVALIDE);
        }
    }
}
