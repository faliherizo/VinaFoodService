package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Position publiée d'une denrée à un site pour estimer un transfert : quantité théorique (unité principale) et coût moyen pondéré. */
public record PositionTransfertVue(UUID denreeId, BigDecimal quantite, BigDecimal coutMoyen) {
}
