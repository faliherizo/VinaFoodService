package ca.vinaitsolution.vinafoodservice.integration.domaine.valeur;

import java.util.Objects;

/**
 * Valeur d'un secret lu au coffre (ADR 0157, 0188) : ne vit qu'en mémoire, le temps de l'appel ou de la vérification de signature.
 * Jamais rendue par l'API, jamais en base ; son affichage est toujours masqué, pour qu'aucun journal ni message ne la reprenne.
 */
public record ValeurSecrete(String valeur) {

    public ValeurSecrete {
        Objects.requireNonNull(valeur, "valeur");
        if (valeur.isEmpty()) {
            throw new IllegalArgumentException("Un secret vide n'est pas un secret");
        }
    }

    @Override
    public String toString() {
        return "ValeurSecrete[masquée]";
    }
}
