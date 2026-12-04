package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.time.LocalDate;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/** Site tel que listé et publié ; « actif » est évalué au jour demandé ; {@code version} est sa version courante (ADR 0040). */
public record InstallationVue(UUID id, String code, String nom, Periode periode, boolean estActive, Optional<UUID> typeId,
                              Implantation implantation, long version) {

    /** Période d'activité : du premier jour inclus à la fermeture exclue. */
    public record Periode(LocalDate activeDu, Optional<LocalDate> activeAu) {
    }

    /** Région facultative, fuseau horaire IANA, capacité facultative (couverts par repas). */
    public record Implantation(Optional<UUID> regionId, String fuseau, OptionalInt capacite) {
    }

    public LocalDate activeDu() {
        return periode.activeDu();
    }

    public Optional<LocalDate> activeAu() {
        return periode.activeAu();
    }
}
