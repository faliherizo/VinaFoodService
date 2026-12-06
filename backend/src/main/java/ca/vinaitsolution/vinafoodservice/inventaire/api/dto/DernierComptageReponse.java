package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** Compte de la dernière prise terminée et l'écart constaté ; pourcentage {@code null} sur un théorique nul. */
public record DernierComptageReponse(BigDecimal quantite, Instant le, BigDecimal ecart, BigDecimal ecartPourcentage, boolean estHorsSeuil) {
}
