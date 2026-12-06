package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Type de données repris (VF-29, ADR 0136) : le code d'une cible de reprise publiée par un module (« denrees », « prix »…). Le
 * module integration n'en connaît aucun : chaque module cible déclare le sien.
 */
public record TypeReprise(String code) {

    static final String INCONNU = "integration.reprise.type-inconnu";
    private static final Pattern FORMAT = Pattern.compile("[a-z][a-z-]{1,29}");

    public TypeReprise {
        if (code == null || !FORMAT.matcher(code).matches()) {
            throw ValidationEchouee.surLeChamp("type", INCONNU);
        }
    }
}
