package ca.vinaitsolution.vinafoodservice.organisation.application;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.DesignerCatalogueTypesCommande;
import ca.vinaitsolution.vinafoodservice.organisation.application.commande.gestionnaire.DesignerCatalogueTypesGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.port.CataloguesReferentiel;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.LireParametresOrganisationRequete;
import ca.vinaitsolution.vinafoodservice.organisation.application.requete.gestionnaire.LireParametresOrganisationGestionnaire;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.CatalogueDisponibleVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.ParametresOrganisationVue;
import ca.vinaitsolution.vinafoodservice.organisation.application.vue.TypeStructureVue;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import ca.vinaitsolution.vinafoodservice.organisation.doublure.ParametresOrganisationMemoire;
import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Désignation par le tenant des catalogues des types de site et de lieu de stockage (VF-01a, CA-4) : aucun nom figé. */
class ParametresOrganisationTest {

    private static final CatalogueDisponibleVue NATURES = new CatalogueDisponibleVue(UUID.randomUUID(), "natures-de-site",
            Map.of("fr-CA", "Natures de site"));
    private static final CatalogueDisponibleVue RANGEMENTS = new CatalogueDisponibleVue(UUID.randomUUID(), "rangements",
            Map.of("fr-CA", "Rangements"));
    /** Catalogue du tenant au-delà de la borne de la liste proposée (plus de 200 catalogues). */
    private static final CatalogueDisponibleVue HORS_BORNE = new CatalogueDisponibleVue(UUID.randomUUID(), "zz-types",
            Map.of("fr-CA", "Types au-delà de la borne"));
    private final LocataireId locataire = new LocataireId(UUID.randomUUID());
    private final ParametresOrganisationMemoire memoire = new ParametresOrganisationMemoire();
    private final CataloguesReferentiel catalogues = new CataloguesReferentiel() {
        @Override
        public List<CatalogueDisponibleVue> catalogues(LocataireId tenant) {
            return List.of(NATURES, RANGEMENTS);
        }

        @Override
        public Optional<CatalogueDisponibleVue> catalogue(LocataireId tenant, CatalogueTypesId catalogue) {
            return Stream.of(NATURES, RANGEMENTS, HORS_BORNE).filter(connu -> connu.id().equals(catalogue.valeur())).findFirst();
        }

        @Override
        public List<TypeStructureVue> valeurs(LocataireId tenant, CatalogueTypesId catalogue) {
            return List.of();
        }
    };
    private final DesignerCatalogueTypesGestionnaire designation = new DesignerCatalogueTypesGestionnaire(memoire,
            catalogues);
    private final LireParametresOrganisationGestionnaire lecture = new LireParametresOrganisationGestionnaire(memoire,
            catalogues);

    @Test
    void doitDesignerLesCataloguesDesDeuxUsages() {
        // Act
        designation.traiter(new DesignerCatalogueTypesCommande(locataire, Optional.of(NATURES.id()), Optional.of(RANGEMENTS.id())));

        // Assert
        assertThat(memoire.charger(locataire).catalogue(UsageCatalogue.TYPES_SITE)).contains(new CatalogueTypesId(NATURES.id()));
        assertThat(memoire.charger(locataire).catalogue(UsageCatalogue.TYPES_LIEU)).contains(new CatalogueTypesId(RANGEMENTS.id()));
    }

    @Test
    void doitDesignerUnCatalogueAuDelaDeLaBorneDeLaListe() {
        // Act
        designation.traiter(new DesignerCatalogueTypesCommande(locataire, Optional.of(HORS_BORNE.id()), Optional.empty()));

        // Assert
        assertThat(memoire.charger(locataire).catalogue(UsageCatalogue.TYPES_SITE)).contains(new CatalogueTypesId(HORS_BORNE.id()));
    }

    @Test
    void doitProposerLesCataloguesDesignesMemeAuDelaDeLaBorne() {
        // Arrange
        designation.traiter(new DesignerCatalogueTypesCommande(locataire, Optional.of(NATURES.id()), Optional.of(HORS_BORNE.id())));

        // Act
        ParametresOrganisationVue vue = lecture.traiter(new LireParametresOrganisationRequete(locataire));

        // Assert
        assertThat(vue.catalogues()).containsExactly(NATURES, RANGEMENTS, HORS_BORNE);
    }

    @Test
    void doitRefuserParChampChaqueCatalogueInconnuDuTenant() {
        // Arrange
        DesignerCatalogueTypesCommande commande = new DesignerCatalogueTypesCommande(locataire, Optional.of(UUID.randomUUID()),
                Optional.of(UUID.randomUUID()));

        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> designation.traiter(commande))
                .extracting(ValidationEchouee::erreurs).asInstanceOf(InstanceOfAssertFactories.list(ErreurChamp.class))
                .containsExactly(new ErreurChamp("catalogueTypesInstallationId", "organisation.parametres.catalogue-inconnu"),
                        new ErreurChamp("catalogueTypesLieuxId", "organisation.parametres.catalogue-inconnu"));
    }

    @Test
    void doitRemplacerLesDeuxDesignations() {
        // Arrange
        designation.traiter(new DesignerCatalogueTypesCommande(locataire, Optional.of(NATURES.id()), Optional.of(RANGEMENTS.id())));

        // Act
        designation.traiter(new DesignerCatalogueTypesCommande(locataire, Optional.empty(), Optional.of(NATURES.id())));

        // Assert
        assertThat(memoire.charger(locataire).catalogue(UsageCatalogue.TYPES_SITE)).isEmpty();
        assertThat(memoire.charger(locataire).catalogue(UsageCatalogue.TYPES_LIEU)).contains(new CatalogueTypesId(NATURES.id()));
    }

    @Test
    void doitLireLesDesignationsEtLesCataloguesProposes() {
        // Arrange
        designation.traiter(new DesignerCatalogueTypesCommande(locataire, Optional.of(NATURES.id()), Optional.empty()));

        // Act
        ParametresOrganisationVue vue = lecture.traiter(new LireParametresOrganisationRequete(locataire));

        // Assert
        assertThat(vue).isEqualTo(new ParametresOrganisationVue(Optional.of(NATURES.id()), Optional.empty(),
                List.of(NATURES, RANGEMENTS)));
    }
}
