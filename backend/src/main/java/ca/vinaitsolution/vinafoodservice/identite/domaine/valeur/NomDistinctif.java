package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Nom distinctif LDAP (RFC 4514) saisi par l'administrateur : base de recherche, base des groupes, compte de service, groupe.
 * Contrôle de forme seulement (paires {@code attribut=valeur} séparées par des virgules, sans caractère de contrôle) ; l'annuaire
 * reste juge de son existence. La comparaison ignore la casse et les espaces autour des séparateurs, comme Active Directory.
 */
public record NomDistinctif(String valeur) {

    public static final String INVALIDE = "identite.annuaire.dn-invalide";
    static final int LONGUEUR_MAXIMALE = 500;
    private static final String PAIRE = "[A-Za-z][A-Za-z0-9.-]*\\s*=\\s*(?:[^,=\\\\\\p{Cntrl}]|\\\\[^\\p{Cntrl}])+";
    private static final Pattern FORME = Pattern.compile(PAIRE + "(?:\\s*,\\s*" + PAIRE + ")*");
    private static final Pattern SEPARATEUR = Pattern.compile("\\s*(?<!\\\\)([,=])\\s*");

    public NomDistinctif {
        if (valeur == null || valeur.isBlank() || valeur.length() > LONGUEUR_MAXIMALE || !FORME.matcher(valeur.strip()).matches()) {
            throw new IllegalArgumentException(INVALIDE);
        }
        valeur = valeur.strip();
    }

    /** Nom saisi pour ce champ, ou une erreur de validation qui le nomme. */
    public static NomDistinctif lire(String champ, String texte) {
        try {
            return new NomDistinctif(texte);
        } catch (IllegalArgumentException invalide) {
            throw ValidationEchouee.surLeChamp(champ, INVALIDE);
        }
    }

    /** Forme de comparaison : minuscules, sans espace autour des séparateurs. */
    public String normalise() {
        return SEPARATEUR.matcher(valeur).replaceAll("$1").toLowerCase(Locale.ROOT);
    }

    public boolean designeLeMeme(NomDistinctif autre) {
        return normalise().equals(autre.normalise());
    }
}
