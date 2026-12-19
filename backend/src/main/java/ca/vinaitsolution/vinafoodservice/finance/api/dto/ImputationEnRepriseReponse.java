package ca.vinaitsolution.vinafoodservice.finance.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Imputation de la file de reprise (VF-41) : genre (ACHAT, ECRITURES), source et identifiant du fait, référence lisible (absente pour
 * une commande ou une réception), état, échecs, prochain essai (en attente seulement), code du dernier échec (nom d'exception),
 * consignation et reprise.
 */
public record ImputationEnRepriseReponse(UUID id, String genre, String source, UUID faitId, String reference, String etat, int essais,
                                         Instant prochainEssai, String dernierCode, Instant consigneeLe, Instant repriseLe) {
}
