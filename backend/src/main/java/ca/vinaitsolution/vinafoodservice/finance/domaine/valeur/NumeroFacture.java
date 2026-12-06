package ca.vinaitsolution.vinafoodservice.finance.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Numéro d'une facture tel que le fournisseur l'a émis : de 1 à {@value #LONGUEUR_MAX} caractères (lettres, chiffres, espace, point,
 * tiret, barre oblique, croisillon), espaces de bord retirés ; unique chez un même fournisseur du tenant.
 */
public record NumeroFacture(String valeur) {

    public static final int LONGUEUR_MAX = 40;
    public static final String INVALIDE = "finance.facture.numero-invalide";
    private static final Pattern FORME = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N} ._/#-]*");

    /** @throws ValidationEchouee sur {@code numero} si le texte est vide, trop long ou d'une forme refusée */
    public NumeroFacture {
        valeur = valeur == null ? "" : valeur.strip();
        if (valeur.length() > LONGUEUR_MAX || !FORME.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("numero", INVALIDE);
        }
    }
}
