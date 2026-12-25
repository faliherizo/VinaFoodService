package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.math.BigDecimal;

/**
 * Réponse du fournisseur à une demande émise : acceptée, ou refusée avec son motif. Une acceptation partielle porte le montant
 * accepté, au cent, strictement inférieur au montant demandé : seul l'écart est contrepassé au budget (ADR 0209).
 */
public record ReponseFournisseurDemande(Boolean acceptee, String motif, BigDecimal montantAccepte) {
}
