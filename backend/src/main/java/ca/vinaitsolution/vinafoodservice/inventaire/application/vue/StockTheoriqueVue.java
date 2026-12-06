package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Stock théorique publié d'une denrée à un site, dans son unité principale (VF-09 : besoins = … − inventaire). */
public record StockTheoriqueVue(UUID denreeId, BigDecimal quantite) {
}
