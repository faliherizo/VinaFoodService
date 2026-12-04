package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.util.UUID;

/** Remplace les deux désignations ; un identifiant absent (null) retire la désignation de cet usage. */
public record DesignationCatalogueTypesDemande(UUID catalogueTypesInstallationId, UUID catalogueTypesLieuxId) {
}
