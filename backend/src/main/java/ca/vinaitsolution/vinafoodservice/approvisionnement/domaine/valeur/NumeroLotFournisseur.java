package ca.vinaitsolution.vinafoodservice.approvisionnement.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * Numéro de lot du fournisseur inscrit au constat d'un article (VF-55, EF-39 ; traçabilité des rappels de produits) : 1 à
 * {@value #MAXIMUM} caractères, espaces de bord retirés, lettres et chiffres ASCII, espace, point, soulignement, barre oblique et trait
 * d'union, commençant par une lettre ou un chiffre — la forme que l'avis de livraison annonce (VF-53), pour que le numéro proposé soit
 * toujours accepté tel quel. Il est conservé, jamais interprété.
 */
public record NumeroLotFournisseur(String valeur) {

    public static final int MAXIMUM = 40;
    public static final String CHAMP = "numeroLot";
    public static final String INVALIDE = "approvisionnement.reception.lot-invalide";
    private static final Pattern FORME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9 ._/-]{0," + (MAXIMUM - 1) + "}");

    /** @throws ValidationEchouee sur {@code numeroLot} si le numéro est absent ou hors de sa forme */
    public NumeroLotFournisseur {
        valeur = valeur == null ? "" : valeur.strip();
        if (!FORME.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
    }

    /**
     * Saisie facultative : vide si rien n'est inscrit (absent ou blanc), le numéro sinon.
     *
     * @throws ValidationEchouee si un numéro est inscrit hors de sa forme
     */
    public static Optional<NumeroLotFournisseur> saisi(Optional<String> texte) {
        return texte.filter(contenu -> !contenu.isBlank()).map(NumeroLotFournisseur::new);
    }
}
