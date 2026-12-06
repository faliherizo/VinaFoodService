package ca.vinaitsolution.vinafoodservice.prevision.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Présences prévues publiées (VF-09) : code de la stratégie du tenant, types de repas désignés ou non, et la prévision de chaque repas
 * (jour, type de repas, nombre de personnes).
 */
public record PresencesPublieesVue(String strategie, boolean typesRepasDesignes, List<Repas> repas) {

    /** Prévision d'un repas. */
    public record Repas(LocalDate jour, UUID typeRepasId, int presences) {
    }

    public PresencesPublieesVue {
        Objects.requireNonNull(strategie, "strategie");
        repas = List.copyOf(repas);
    }
}
