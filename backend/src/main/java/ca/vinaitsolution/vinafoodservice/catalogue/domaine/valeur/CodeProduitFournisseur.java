package ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/** Code d'un produit dans le catalogue du fournisseur (ex. {@code DN-44120}), tel qu'il figure sur ses listes de prix et ses factures. */
public record CodeProduitFournisseur(String valeur) {

    static final String INVALIDE = "catalogue.article.code-invalide";
    private static final Pattern FORMAT = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N} ./_-]{0,39}");

    public CodeProduitFournisseur {
        String nettoye = valeur == null ? "" : valeur.strip();
        if (!FORMAT.matcher(nettoye).matches()) {
            throw ValidationEchouee.surLeChamp("codeProduit", INVALIDE);
        }
        valeur = nettoye;
    }
}
