package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Stock théorique (unité principale) et coût moyen pondéré d'une denrée au site émetteur, pour estimer un transfert. */
public record PositionStockVue(UUID denreeId, BigDecimal quantite, BigDecimal coutMoyen) {
}
