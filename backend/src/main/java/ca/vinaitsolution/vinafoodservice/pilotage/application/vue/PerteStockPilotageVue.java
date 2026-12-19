package ca.vinaitsolution.vinafoodservice.pilotage.application.vue;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/** Perte d'une denrée supérieure au stock qui la précédait (EF-63, VF-39) : mouvement, denrée, instant, quantité perdue, stock avant. */
public record PerteStockPilotageVue(UUID mouvementId, UUID denreeId, Instant survenueLe, BigDecimal perdue, BigDecimal stockAvant) {

    public PerteStockPilotageVue {
        Objects.requireNonNull(mouvementId, "mouvementId");
        Objects.requireNonNull(denreeId, "denreeId");
        Objects.requireNonNull(survenueLe, "survenueLe");
        Objects.requireNonNull(perdue, "perdue");
        Objects.requireNonNull(stockAvant, "stockAvant");
    }
}
