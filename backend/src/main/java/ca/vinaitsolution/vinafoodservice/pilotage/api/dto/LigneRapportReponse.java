package ca.vinaitsolution.vinafoodservice.pilotage.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Ligne d'un rapport ; les valeurs de B, l'écart et l'attribution sont nuls sans comparaison, l'attribution aussi pour les pertes.
 * {@code cle} et {@code libelle} sont nuls pour le total, l'organisation, une perte sans repas ou un site sans prestataire.
 */
public record LigneRapportReponse(UUID cle, String libelle, BigDecimal montantA, BigDecimal montantB, BigDecimal ecart,
                                  BigDecimal ecartPourcentage, BigDecimal quantiteA, BigDecimal quantiteB, BigDecimal coutUnitaireA,
                                  BigDecimal coutUnitaireB, BigDecimal ecartMoyenne, boolean partielA, boolean partielB,
                                  AttributionVariationReponse attribution) {
}
