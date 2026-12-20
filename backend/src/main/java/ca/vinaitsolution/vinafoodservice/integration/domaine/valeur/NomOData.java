package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Nom distant d'une collection ou d'un champ OData (VF-47, ADR 0175) : identifiant OData simple, sans point, barre, espace, guillemet
 * ni paramètre, pour que l'adaptateur compose URL et {@code $filter} sans jamais y concaténer une chaîne libre.
 */
public record NomOData(String valeur) {

    public static final String INVALIDE = "integration.profil.nom-invalide";
    private static final Pattern IDENTIFIANT = Pattern.compile("[A-Za-z_][A-Za-z0-9_]{0,127}");

    public NomOData {
        if (valeur == null || !IDENTIFIANT.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp("nom", INVALIDE);
        }
    }

    @Override
    public String toString() {
        return valeur;
    }
}
