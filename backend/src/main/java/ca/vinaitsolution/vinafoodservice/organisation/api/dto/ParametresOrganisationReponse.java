package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.util.List;
import java.util.UUID;

/** {@code catalogueTypesInstallationId} est absent (null) tant que le tenant n'a désigné aucun catalogue. */
public record ParametresOrganisationReponse(UUID catalogueTypesInstallationId, List<CatalogueDisponibleReponse> catalogues) {
}
