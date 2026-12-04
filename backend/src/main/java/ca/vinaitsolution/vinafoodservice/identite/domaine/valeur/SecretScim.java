package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Optional;
import java.util.regex.Pattern;

/** Partie secrète du jeton SCIM d'un tenant : 32 octets aléatoires en base64url, sans remplissage (ADR 0111). Jamais affichée. */
public record SecretScim(String valeur) {

    private static final Pattern FORMAT = Pattern.compile("[A-Za-z0-9_-]{43}");

    public SecretScim {
        if (valeur == null || !FORMAT.matcher(valeur).matches()) {
            throw new IllegalArgumentException("Secret SCIM mal formé");
        }
    }

    /** Secret lu d'un jeton présenté ; vide s'il est mal formé (le refus ne dit pas pourquoi). */
    public static Optional<SecretScim> lire(String valeur) {
        return valeur != null && FORMAT.matcher(valeur).matches() ? Optional.of(new SecretScim(valeur)) : Optional.empty();
    }

    @Override
    public String toString() {
        return "SecretScim[***]";
    }
}
