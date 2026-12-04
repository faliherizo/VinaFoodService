package ca.vinaitsolution.vinafoodservice.organisation.api.dto;

import java.util.List;
import java.util.UUID;

/** Un identifiant de catalogue est absent (null) tant que le tenant n'a rien désigné pour cet usage. */
public record ParametresOrganisationReponse(UUID catalogueTypesInstallationId, UUID catalogueTypesLieuxId,
                                            List<CatalogueDisponibleReponse> catalogues) {
}
