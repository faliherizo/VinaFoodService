package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/** Variation appliquée : rang, nature, repas touchés et paramètres de sa nature ({@code null} sinon). */
public record VariationSimuleeReponse(int rang, String nature, int repasTouches, Integer jour, UUID typeRepasId, UUID remplaceId,
                                      UUID proposeId, String mode, BigDecimal valeur, UUID contingentId, UUID denreeId, UUID metsId) {
}
