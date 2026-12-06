package ca.vinaitsolution.vinafoodservice.production.application.vue;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Productions d'un site pour un jour, et le seuil d'écart du tenant qui décide quand un motif est exigé. */
public record JourneeProductionVue(UUID siteId, LocalDate jour, int seuilEcartPourcentage, List<ProductionVue> productions) {

    public JourneeProductionVue {
        productions = List.copyOf(productions);
    }
}
