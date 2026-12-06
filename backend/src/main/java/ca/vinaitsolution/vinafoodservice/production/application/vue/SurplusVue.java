package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

/**
 * Surplus du registre : repas, mets, portions, conservation (limite et lieu) et production d'origine. Le réemploi proposé (EF-48)
 * relève de VF-19 : {@code AUCUN_PROPOSE} jusque-là.
 */
public record SurplusVue(UUID id, Repas repas, Mets mets, Conservation conservation, Optional<UUID> productionId, String reemploi,
                         Instant saisieLe) {

    /** Jour et type de repas. */
    public record Repas(LocalDate jour, UUID typeRepasId) {
    }

    /** Mets et portions laissées. */
    public record Mets(UUID recetteId, String nom, BigDecimal portions) {
    }

    /** Date limite d'utilisation et lieu de rangement. */
    public record Conservation(LocalDate utiliserAuPlusTard, UUID lieuId, String nomLieu) {
    }
}
