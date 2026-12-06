package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;

/** Surplus encore utilisable qu'on peut congeler, avec les portions qui ne le sont pas déjà. */
public record SurplusCongelableVue(SurplusInventaireVue surplus, BigDecimal portionsCongelables) {
}
