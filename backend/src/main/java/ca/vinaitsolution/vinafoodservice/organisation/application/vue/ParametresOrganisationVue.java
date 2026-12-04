package ca.vinaitsolution.vinafoodservice.organisation.application.vue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Catalogues désignés pour chaque usage (ou aucun) et catalogues du tenant parmi lesquels choisir (référentiel borné). */
public record ParametresOrganisationVue(Optional<UUID> catalogueTypesInstallationId, Optional<UUID> catalogueTypesLieuxId,
                                        List<CatalogueDisponibleVue> catalogues) {

    public ParametresOrganisationVue {
        catalogues = List.copyOf(catalogues);
    }
}
