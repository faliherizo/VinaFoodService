package ca.vinaitsolution.vinafoodservice.inventaire.application.vue;

import java.math.BigDecimal;
import java.util.UUID;

/** Valeur de l'inventaire complet d'un site de la portée (EF-31). */
public record ValeurSiteVue(UUID siteId, String code, String nom, BigDecimal valeur, long nombreDenrees) {
}
