package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.List;
import java.util.UUID;

/** Préparation d'une demande de crédit ou de charge : facture, lignes en écart retenues (par denrée) et motif. */
public record PreparationAjustementDemande(UUID factureId, List<UUID> denreeIds, String motif) {
}
