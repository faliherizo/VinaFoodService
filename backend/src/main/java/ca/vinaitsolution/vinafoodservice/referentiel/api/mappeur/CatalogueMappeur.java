package ca.vinaitsolution.vinafoodservice.referentiel.api.mappeur;

import ca.vinaitsolution.vinafoodservice.commun.api.dto.PageReponse;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.CatalogueReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.CorrespondanceReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.ResolutionCodeReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.api.dto.ValeurCatalogueReponse;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CatalogueVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.CorrespondanceVue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;

import java.util.Optional;

/** Vues → réponses HTTP des catalogues (MT-04). */
public final class CatalogueMappeur {

    private CatalogueMappeur() {
    }

    public static CatalogueReponse catalogue(CatalogueVue vue) {
        return new CatalogueReponse(vue.id(), vue.code(), vue.libelles(), vue.version());
    }

    public static ValeurCatalogueReponse valeur(ValeurCatalogueVue vue) {
        return new ValeurCatalogueReponse(vue.id(), vue.catalogueId(), vue.code(), vue.libelles(), vue.ordre(),
                vue.effetDu(), vue.effetAu().orElse(null), vue.estEnVigueur(), vue.estSuspendue());
    }

    public static CorrespondanceReponse correspondance(CorrespondanceVue vue) {
        return new CorrespondanceReponse(vue.id(), vue.catalogueId(), vue.systemeSource(), vue.codeSource(),
                vue.valeurId(), vue.codeValeur(), vue.effetDu(), vue.effetAu().orElse(null), vue.estEnVigueur());
    }

    public static PageReponse<ValeurCatalogueReponse> valeurs(Page<ValeurCatalogueVue> page) {
        return new PageReponse<>(page.elements().stream().map(CatalogueMappeur::valeur).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }

    public static PageReponse<CorrespondanceReponse> correspondances(Page<CorrespondanceVue> page) {
        return new PageReponse<>(page.elements().stream().map(CatalogueMappeur::correspondance).toList(), page.page(),
                page.taille(), page.total(), page.totalPages());
    }

    public static ResolutionCodeReponse resolution(Optional<ValeurCatalogueVue> valeur) {
        return new ResolutionCodeReponse(valeur.isPresent(), valeur.map(CatalogueMappeur::valeur).orElse(null));
    }
}
