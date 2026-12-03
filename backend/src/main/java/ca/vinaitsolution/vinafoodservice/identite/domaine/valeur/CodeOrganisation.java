package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Locale;
import java.util.regex.Pattern;

/** Code de l'organisation (tenant) vers laquelle se connecter : celui du lien direct, saisi avant toute session (MT-12, règle 7). */
public record CodeOrganisation(String valeur) {

    public static final String CHAMP = "organisation";
    static final String INVALIDE = "identite.connexion.organisation-invalide";
    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9][A-Za-z0-9-]{0,59}");

    public CodeOrganisation {
        if (valeur == null || !FORMAT.matcher(valeur.strip()).matches()) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
        valeur = valeur.strip().toLowerCase(Locale.ROOT);
    }
}
