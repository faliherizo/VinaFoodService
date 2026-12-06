package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Une denrée de la simulation, dans son unité principale : stock théorique, besoin et achat requis au-delà du stock, à la référence
 * et au scénario ; nom et unité {@code null} si le catalogue ne la connaît plus.
 */
public record DenreeSimuleeReponse(UUID denreeId, String nom, UUID unitePrincipaleId, BigDecimal stock, BigDecimal besoinReference,
                                   BigDecimal besoinScenario, BigDecimal achatReference, BigDecimal achatScenario) {
}
