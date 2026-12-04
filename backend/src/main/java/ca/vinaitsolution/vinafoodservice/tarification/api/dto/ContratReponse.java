package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Contrat d'approvisionnement : fournisseur, numéro, période, sites, état au jour de la lecture et version ; {@code prixConvenus}
 * n'est rempli que sur la fiche (nul dans la liste).
 */
public record ContratReponse(UUID id, UUID fournisseurId, String numero, LocalDate debut, LocalDate fin, List<UUID> siteIds,
                             int nombrePrixConvenus, String etat, long version, List<PrixConvenuReponse> prixConvenus) {
}
