package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Méthode par laquelle une session de la plateforme a été ouverte (ADR 0045) : compte local (ADR 0039) ou annuaire LDAPS de
 * l'organisme. Portée par le jeton ({@code methode}) : la session n'est valable que pour la génération du compte de cette méthode.
 * Liste fermée par le code : ce sont deux chaînes d'authentification, non une donnée du tenant.
 */
public enum MethodeAuthentification {
    LOCALE("locale"),
    ANNUAIRE("annuaire");

    private final String code;

    MethodeAuthentification(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }

    /** Méthode de ce code ; rien pour un code inconnu (jeton ou ligne altérés). */
    public static Optional<MethodeAuthentification> parCode(String code) {
        return Arrays.stream(values()).filter(methode -> methode.code.equals(code)).findFirst();
    }
}
