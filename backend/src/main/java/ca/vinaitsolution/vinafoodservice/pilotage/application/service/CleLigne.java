package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import java.util.Comparator;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Clé d'une ligne consolidée : identifiant et libellé sur l'axe ; aucune pour l'organisation, une perte sans repas ou un site sans
 * prestataire. Les lignes se trient par libellé (sans libellé à la fin), puis par identifiant.
 */
public record CleLigne(Optional<UUID> id, Optional<String> libelle) {

    public static final CleLigne AUCUNE = new CleLigne(Optional.empty(), Optional.empty());

    public static final Comparator<CleLigne> ORDRE = Comparator
            .comparing((CleLigne cle) -> cle.libelle().orElse(null), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
            .thenComparing(cle -> cle.id().map(UUID::toString).orElse(""));

    public CleLigne {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(libelle, "libelle");
    }

    public static CleLigne de(UUID id, Optional<String> libelle) {
        return new CleLigne(Optional.of(id), libelle);
    }
}
