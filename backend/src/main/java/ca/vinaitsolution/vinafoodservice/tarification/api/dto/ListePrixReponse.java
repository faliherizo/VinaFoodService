package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Liste de prix : fournisseur, période de vigueur ({@code finVigueur} nul tant qu'aucune liste ne la suit, ou si elle est rejetée),
 * source, état, compteurs, instant du chargement et version.
 */
public record ListePrixReponse(UUID id, UUID fournisseurId, LocalDate enVigueurLe, LocalDate finVigueur, String source, String etat,
                               int nombreLignes, int enQuarantaine, int enErreur, Instant chargeeLe, long version) {
}
