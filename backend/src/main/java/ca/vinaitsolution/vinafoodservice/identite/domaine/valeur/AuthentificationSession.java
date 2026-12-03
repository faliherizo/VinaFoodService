package ca.vinaitsolution.vinafoodservice.identite.domaine.valeur;

import java.util.Objects;

/**
 * Ce qu'une session de la plateforme dit de l'authentification qui l'a ouverte (ADR 0039, ADR 0045) : méthode, génération du compte
 * de cette méthode (révocation) et second facteur vérifié ou non (une session sans second facteur n'est pas renouvelée hors réseau).
 */
public record AuthentificationSession(MethodeAuthentification methode, int generation, boolean avecSecondFacteur) {

    public AuthentificationSession {
        Objects.requireNonNull(methode, "methode");
        if (generation < 0) {
            throw new IllegalArgumentException("Génération négative");
        }
    }
}
