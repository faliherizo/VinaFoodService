package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Valeur de l'inventaire d'un site et nombre de denrées qui y ont une position non nulle. */
public record StockSiteVue(UUID siteId, BigDecimal valeur, long nombreDenrees) {
}
