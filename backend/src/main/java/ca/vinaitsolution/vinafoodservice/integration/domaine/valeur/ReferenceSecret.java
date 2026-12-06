package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

/**
 * Nom d'un secret rangé au coffre de l'exploitation (ADR 0157) : jamais la valeur du secret, qui ne passe ni par l'API ni par la base.
 * Minuscules, chiffres, points, tirets et soulignés, 1 à 63 caractères.
 */
public record ReferenceSecret(String nom) {

    public static final String INVALIDE = "integration.echanges.secret-invalide";

    public ReferenceSecret {
        if (nom == null || !nom.matches("[a-z0-9][a-z0-9._-]{0,62}")) {
            throw ValidationEchouee.surLeChamp("secret", INVALIDE);
        }
    }
}
