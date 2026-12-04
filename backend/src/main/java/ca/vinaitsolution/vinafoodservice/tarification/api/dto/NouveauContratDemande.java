package ca.vinaitsolution.vinafoodservice.tarification.api.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Nouveau contrat : fournisseur, numéro unique du tenant, période et sites desservis. */
public record NouveauContratDemande(UUID fournisseurId, String numero, LocalDate debut, LocalDate fin, List<UUID> siteIds) {
}
