package ca.vinaitsolution.vinafoodservice.inventaire.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Position d'une denrée au site (EF-33) ; alerte {@code STOCK_NEGATIF}, {@code ECART_HORS_SEUIL} ou {@code null}. */
public record PositionDenreeReponse(UUID denreeId, String code, String nom, UUID unitePrincipaleId, BigDecimal theorique, BigDecimal valeur,
                                    BigDecimal coutUnitaire, DernierComptageReponse dernierComptage, String alerte) {
}
