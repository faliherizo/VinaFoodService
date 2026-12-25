package ca.vinaitsolution.vinafoodservice.organisation.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.TypesSitePublies;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.CatalogueDisponibleVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.ParametresOrganisationMemoire;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.TypesSitePubliesContrat;
import ca.vinaitsolution.vinafoodservice.organisation.infrastructure.referentiel.adaptateur.TypesStructureAdaptateur;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/** Contrat du port publié joué contre l'adaptateur : paramètres du tenant (doublure à contrat) et catalogue désigné du référentiel. */
class TypesSitePubliesAdaptateurTest implements TypesSitePubliesContrat {

    private static final CatalogueTypesId CATALOGUE = new CatalogueTypesId(UUID.fromString("00000000-0000-4000-8000-0000000090c1"));

    @Override
    public TypesSitePublies typesSite() {
        ParametresOrganisationMemoire parametres = new ParametresOrganisationMemoire();
        parametres.enregistrer(new ParametresOrganisation(AVEC_DESIGNATION, Map.of(UsageCatalogue.TYPES_SITE, CATALOGUE)));
        return new TypesStructureAdaptateur(parametres, new CataloguesReferentiel() {
            @Override
            public List<CatalogueDisponibleVue> catalogues(LocataireId locataire) {
                return List.of();
            }

            @Override
            public Optional<CatalogueDisponibleVue> catalogue(LocataireId locataire, CatalogueTypesId catalogue) {
                return Optional.empty();
            }

            @Override
            public List<TypeStructureVue> valeurs(LocataireId locataire, CatalogueTypesId catalogue) {
                return CATALOGUE.equals(catalogue) ? List.of(CAMP_ELOIGNE, CAFETERIA_RETIREE) : List.of();
            }
        });
    }
}
