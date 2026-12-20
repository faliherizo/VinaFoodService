package ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Rôle d'un catalogue désigné par le tenant pour un module (ex. {@code recette.allergene}, ST-13 bis) : défini par le code du module qui
 * le lit, jamais par le tenant ; le catalogue qui le joue est une donnée du tenant (ADR 0005).
 */
public record RoleCatalogue(String valeur) {

    static final String INVALIDE = "referentiel.designation.role-invalide";
    private static final Pattern FORMAT = Pattern.compile("[a-z]{2,30}(\\.[a-z-]{2,30}){1,2}");

    public RoleCatalogue {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("role", INVALIDE);
        }
    }
}
