package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.referentiel.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesSitePublies;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesStructure;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Types de site ou de lieu de stockage = valeurs du catalogue que le tenant a désigné pour l'usage dans ses paramètres ; aucun nom de catalogue
 * n'est connu du logiciel. Sans désignation, aucun type n'est proposé. Publie aussi les types de site aux autres modules (VF-90).
 */
@Component
public class TypesStructureAdaptateur implements TypesStructure, TypesSitePublies {

    private final ParametresOrganisationRepository parametres;
    private final CataloguesReferentiel catalogues;

    public TypesStructureAdaptateur(ParametresOrganisationRepository parametres, CataloguesReferentiel catalogues) {
        this.parametres = parametres;
        this.catalogues = catalogues;
    }

    @Override
    @ReferentielBorne
    public List<TypeStructureVue> types(LocataireId locataire, UsageCatalogue usage) {
        return parametres.charger(locataire).catalogue(usage)
                .map(catalogue -> catalogues.valeurs(locataire, catalogue))
                .orElse(List.of());
    }

    @Override
    @ReferentielBorne
    public List<TypeStructureVue> typesSite(LocataireId locataire) {
        return types(locataire, UsageCatalogue.TYPES_SITE);
    }
}
