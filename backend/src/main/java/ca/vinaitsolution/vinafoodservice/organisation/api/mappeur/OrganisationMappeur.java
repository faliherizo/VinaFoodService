package ca.vinaitsolution.vinafoodservice.organisation.api.mappeur;

import ca.vinaitsolution.vinafoodservice.organisation.api.dto.CatalogueDisponibleReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.InstallationReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.LieuStockageReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.ParametresOrganisationReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.RegionReponse;
import ca.vinaitsolution.vinafoodservice.organisation.api.dto.TypeStructureReponse;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.InstallationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.LieuStockageVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.ParametresOrganisationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.RegionVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;

/** Vues → réponses HTTP. */
public final class OrganisationMappeur {

    private OrganisationMappeur() {
    }

    public static InstallationReponse installation(InstallationVue vue) {
        InstallationVue.Implantation implantation = vue.implantation();
        return new InstallationReponse(vue.id(), vue.code(), vue.nom(), vue.activeDu(), vue.activeAu().orElse(null),
                vue.estActive(), vue.typeId().orElse(null), implantation.regionId().orElse(null), implantation.fuseau(),
                implantation.capacite().isPresent() ? implantation.capacite().getAsInt() : null, vue.version());
    }

    public static TypeStructureReponse type(TypeStructureVue vue) {
        return new TypeStructureReponse(vue.id(), vue.code(), vue.libelles(), vue.estEnVigueur());
    }

    public static ParametresOrganisationReponse parametres(ParametresOrganisationVue vue) {
        return new ParametresOrganisationReponse(vue.catalogueTypesInstallationId().orElse(null),
                vue.catalogueTypesLieuxId().orElse(null), vue.catalogues().stream()
                .map(catalogue -> new CatalogueDisponibleReponse(catalogue.id(), catalogue.code(), catalogue.libelles()))
                .toList());
    }

    public static LieuStockageReponse lieuStockage(LieuStockageVue vue) {
        return new LieuStockageReponse(vue.id(), vue.installationId(), vue.code(), vue.nom(), vue.typeId().orElse(null));
    }

    public static RegionReponse region(RegionVue vue) {
        return new RegionReponse(vue.id(), vue.code(), vue.nom());
    }
}
