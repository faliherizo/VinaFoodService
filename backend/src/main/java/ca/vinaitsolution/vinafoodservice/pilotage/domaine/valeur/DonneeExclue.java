package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Donnée d'un repas exclue des calculs par le traitement d'une anomalie (EF-63, VF-39, ADR 0167) : la présence réelle ou la
 * production d'un repas d'un site à un jour. Elle se lit dans la clé de l'anomalie — « type:nature:site|jour|type de repas:repère » —
 * puisque la donnée d'une anomalie sur un repas porte la clé de sa saisie tracée. Les autres natures (compte, perte, réception)
 * n'alimentent ni la prévision, ni la popularité, ni les quantités, ni les rapports de coûts par repas : elles ne sont pas publiées.
 */
public record DonneeExclue(NatureObjetAnomalie nature, UUID site, LocalDate jour, UUID typeRepas) {

    private static final int SEGMENTS_CLE = 4;
    private static final int SEGMENTS_REPAS = 3;

    public DonneeExclue {
        Objects.requireNonNull(nature, "nature");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(jour, "jour");
        Objects.requireNonNull(typeRepas, "typeRepas");
    }

    /** Donnée du repas visée par la clé d'une anomalie ; vide pour une autre nature ou une clé mal formée. */
    public static Optional<DonneeExclue> deLaCle(String cleAnomalie) {
        String[] segments = cleAnomalie.split(":", SEGMENTS_CLE);
        if (segments.length < SEGMENTS_CLE - 1) {
            return Optional.empty();
        }
        Optional<NatureObjetAnomalie> nature = repas(segments[1]);
        String[] repas = segments[2].split("\\|");
        if (nature.isEmpty() || repas.length != SEGMENTS_REPAS) {
            return Optional.empty();
        }
        try {
            return Optional.of(new DonneeExclue(nature.get(), UUID.fromString(repas[0]), LocalDate.parse(repas[1]),
                    UUID.fromString(repas[2])));
        } catch (IllegalArgumentException | DateTimeParseException malFormee) {
            return Optional.empty();
        }
    }

    private static Optional<NatureObjetAnomalie> repas(String nom) {
        return NatureObjetAnomalie.PRESENCE.name().equals(nom) ? Optional.of(NatureObjetAnomalie.PRESENCE)
                : Optional.of(NatureObjetAnomalie.PRODUCTION).filter(production -> production.name().equals(nom));
    }
}
