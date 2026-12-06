package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Compte d'une denrée, dans l'unité choisie ; {@code confirme} accepte un écart hors seuil (EF-63). */
public record ComptageDemande(BigDecimal quantite, UUID uniteId, Boolean confirme) {
}
