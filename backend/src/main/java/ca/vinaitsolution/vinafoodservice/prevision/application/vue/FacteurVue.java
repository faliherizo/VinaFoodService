package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.time.LocalDate;
import java.util.UUID;

/** Facteur déclaré sur un site (VF-16, CA-4). */
public record FacteurVue(UUID id, UUID siteId, String nature, UUID typeId, Periode periode, int effetPourcentage, String description) {

    /** Du premier au dernier jour inclus. */
    public record Periode(LocalDate du, LocalDate au) {
    }
}
