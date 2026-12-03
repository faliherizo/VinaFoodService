package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Catalogue désigné (ou aucun) et catalogues du tenant parmi lesquels choisir (référentiel borné). */
public record ParametresOrganisationVue(Optional<UUID> catalogueTypesInstallationId, List<CatalogueDisponibleVue> catalogues) {

    public ParametresOrganisationVue {
        catalogues = List.copyOf(catalogues);
    }
}
