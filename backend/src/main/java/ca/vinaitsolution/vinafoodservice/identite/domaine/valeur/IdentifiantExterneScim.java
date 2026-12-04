package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Identifiant de la personne ou du groupe dans le répertoire du client ({@code externalId} SCIM) : pour Entra, l'{@code objectId},
 * qui est aussi le sujet externe ({@code oid}) de ses jetons (ADR 0036, 0111).
 */
public record IdentifiantExterneScim(String valeur) {

    public static final String CHAMP = "externalId";
    static final String INVALIDE = "identite.scim.identifiant-externe-invalide";
    private static final Pattern FORMAT = Pattern.compile("[!-~]{1,200}");

    public IdentifiantExterneScim {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
    }
}
