package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Saisie de la tablette : clé d'idempotence générée par le client, type ({@code CONSTAT_RECEPTION}, {@code COMPTE_INVENTAIRE}),
 * instant de la saisie et contenu du type (un seul des deux).
 */
public record OperationSynchronisationDemande(UUID operationId, String type, Instant saisieLe, ConstatSynchronisationDemande constat,
                                              CompteSynchronisationDemande compte) {
}
