package ca.vinaitsolution.vinafoodservice.organisation.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.entite.ParametresOrganisation;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.port.ParametresOrganisationRepository;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.CatalogueTypesId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.UsageCatalogue;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du port des paramètres, exécuté contre la doublure et contre PostgreSQL (LSP). */
public interface ParametresOrganisationContrat {

    ParametresOrganisationRepository parametres();

    @Test
    default void doitRendreDesParametresInitiauxSansDesignation() {
        // Act
        ParametresOrganisation lus = parametres().charger(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(lus.catalogue(UsageCatalogue.TYPES_SITE)).isEmpty();
        assertThat(lus.catalogue(UsageCatalogue.TYPES_LIEU)).isEmpty();
    }

    @Test
    default void doitRelireChaqueUsageSeparement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CatalogueTypesId sites = new CatalogueTypesId(UUID.randomUUID());
        CatalogueTypesId lieux = new CatalogueTypesId(UUID.randomUUID());

        // Act
        parametres().enregistrer(new ParametresOrganisation(locataire,
                Map.of(UsageCatalogue.TYPES_SITE, sites, UsageCatalogue.TYPES_LIEU, lieux)));

        // Assert
        assertThat(parametres().charger(locataire).catalogue(UsageCatalogue.TYPES_SITE)).contains(sites);
        assertThat(parametres().charger(locataire).catalogue(UsageCatalogue.TYPES_LIEU)).contains(lieux);
    }

    @Test
    default void doitRelireLaDesignationPuisSonRetrait() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        ParametresOrganisation parametres = ParametresOrganisation.initiaux(locataire);
        parametres.designer(UsageCatalogue.TYPES_LIEU, Optional.of(new CatalogueTypesId(UUID.randomUUID())));
        parametres().enregistrer(parametres);
        parametres.designer(UsageCatalogue.TYPES_LIEU, Optional.empty());

        // Act
        parametres().enregistrer(parametres);

        // Assert
        assertThat(parametres().charger(locataire).catalogue(UsageCatalogue.TYPES_LIEU)).isEmpty();
    }

    @Test
    default void doitIsolerLaDesignationDuTenant() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        CatalogueTypesId catalogue = new CatalogueTypesId(UUID.randomUUID());
        parametres().enregistrer(new ParametresOrganisation(locataire, Map.of(UsageCatalogue.TYPES_SITE, catalogue)));

        // Act
        ParametresOrganisation autreTenant = parametres().charger(new LocataireId(UUID.randomUUID()));

        // Assert
        assertThat(parametres().charger(locataire).catalogue(UsageCatalogue.TYPES_SITE)).contains(catalogue);
        assertThat(autreTenant.catalogue(UsageCatalogue.TYPES_SITE)).isEmpty();
    }
}
