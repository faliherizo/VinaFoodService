package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Coût de revient par portion d'un mets au site et au jour demandés ; partiel si un ingrédient n'a pas de prix (ADR 0116). */
public record CoutMetsVue(UUID recetteId, BigDecimal coutParPortion, boolean estPartiel) {
}
