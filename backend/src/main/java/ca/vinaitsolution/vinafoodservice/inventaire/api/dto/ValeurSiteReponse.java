package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Valeur de l'inventaire complet d'un site (EF-31), au cent. */
public record ValeurSiteReponse(UUID siteId, String code, String nom, BigDecimal valeur, long nombreDenrees) {
}
