package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Perte d'une denrée qui dépasse le stock du site juste avant elle (VF-39) : le mouvement, son instant, la quantité perdue (positive)
 * et le stock théorique qui la précédait, dans l'unité de stock de la denrée.
 */
public record PerteStockPublieeVue(UUID mouvementId, UUID denreeId, Instant survenueLe, BigDecimal perdue, BigDecimal stockAvant) {

    public PerteStockPublieeVue {
        Objects.requireNonNull(mouvementId, "mouvementId");
        Objects.requireNonNull(denreeId, "denreeId");
        Objects.requireNonNull(survenueLe, "survenueLe");
        Objects.requireNonNull(perdue, "perdue");
        Objects.requireNonNull(stockAvant, "stockAvant");
    }
}
