package ca.vinaitsolution.vinafoodservice.menu.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Variation d'un scénario (VF-20) : {@code nature} — {@code remplacement} (jour et type de repas facultatifs, ensemble ;
 * {@code remplaceId}, {@code proposeId}), {@code presences} ({@code mode} POURCENTAGE ou ABSOLU, {@code valeur}, {@code contingentId}
 * facultatif), {@code prix} ({@code denreeId}, {@code valeur} en %), {@code part} ({@code metsId}, {@code valeur} en %).
 */
public record VariationSimulationDemande(String nature, Integer jour, UUID typeRepasId, UUID remplaceId, UUID proposeId, String mode,
                                         BigDecimal valeur, UUID contingentId, UUID denreeId, UUID metsId) {
}
