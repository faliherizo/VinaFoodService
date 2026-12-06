package ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur;

import java.util.List;
import java.util.Objects;

/**
 * Facteur d'une popularité (ADR 0104) : sa source, s'il a filtré les services observés ({@code retenu}) ou a été relâché faute
 * d'observations, et ses valeurs (identifiants, noms, dates ou nombre, selon la source).
 */
public record FacteurPopularite(SourcePopularite source, boolean retenu, List<String> valeurs) {

    public FacteurPopularite {
        Objects.requireNonNull(source, "source");
        valeurs = List.copyOf(valeurs);
    }
}
