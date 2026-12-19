package ca.vinaitsolution.vinafoodservice.synchronisation.api.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Saisie de la tablette : clé d'idempotence générée par le client, type ({@code CONSTAT_RECEPTION}, {@code COMPTE_INVENTAIRE},
 * {@code PRODUCTION_REPAS}, {@code SURPLUS_REPAS}, {@code CONGELATION_SURPLUS}, {@code SORTIE_CONGELATION}, {@code INSCRIPTION_LOT}),
 * instant de la saisie et contenu du type : seul le champ du type est lu.
 */
public record OperationSynchronisationDemande(UUID operationId, String type, Instant saisieLe, ConstatSynchronisationDemande constat,
                                              CompteSynchronisationDemande compte, ProductionSynchronisationDemande production,
                                              SurplusSynchronisationDemande surplus, CongelationSynchronisationDemande congelation,
                                              SortieCongelationSynchronisationDemande sortie, InscriptionLotSynchronisationDemande lot) {
}
