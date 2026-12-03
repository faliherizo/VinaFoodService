package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.regex.Pattern;

/**
 * Attribut LDAP qui porte l'identifiant de connexion ({@code sAMAccountName} pour Active Directory, {@code uid} pour OpenLDAP).
 * Restreint à la forme d'un nom d'attribut (RFC 4512) : il entre dans un filtre de recherche, il ne doit rien pouvoir y ajouter.
 */
public record AttributAnnuaire(String valeur) {

    public static final String CHAMP = "attributIdentifiant";
    public static final String INVALIDE = "identite.annuaire.attribut-invalide";
    private static final Pattern FORME = Pattern.compile("[A-Za-z][A-Za-z0-9-]{0,63}");

    public AttributAnnuaire {
        if (valeur == null || !FORME.matcher(valeur).matches()) {
            throw ValidationEchouee.surLeChamp(CHAMP, INVALIDE);
        }
    }
}
