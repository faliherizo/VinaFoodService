package ca.vinaitsolution.vinafoodservice.incident.domaine.valeur;

import java.util.Objects;

/**
 * Facteurs publiés d'une détection (ADR 0104, ADR 0196) : nombre d'entrées constatées et règle appliquée (seuil, fenêtre). Le genre
 * d'activité se lit dans la nature de l'événement.
 */
public record FacteursDetection(long nombre, RegleDetection regle) {

    public FacteursDetection {
        Objects.requireNonNull(regle, "regle");
        if (nombre < 0) {
            throw new IllegalArgumentException("nombre négatif");
        }
    }
}
