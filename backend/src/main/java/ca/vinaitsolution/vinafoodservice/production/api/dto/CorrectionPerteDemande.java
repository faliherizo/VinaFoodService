package ca.vinaitsolution.vinafoodservice.production.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Correction motivée d'une perte : quantité (0 annule), catégorie, cause, motif ; confirmation d'un dépassement (EF-63). */
public record CorrectionPerteDemande(BigDecimal quantite, UUID categorieId, UUID causeId, String motif, Boolean confirmerDepassement) {
}
