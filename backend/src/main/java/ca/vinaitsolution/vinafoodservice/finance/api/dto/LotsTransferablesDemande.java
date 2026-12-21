package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.util.UUID;

/** Site émetteur et denrée dont les lots en stock sont demandés (les deux exigés). */
public record LotsTransferablesDemande(UUID siteId, UUID denreeId) {
}
