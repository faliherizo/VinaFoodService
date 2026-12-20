package ca.vinaitsolution.vinafoodservice.referentiel.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.Catalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.entite.DesignationCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.CatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.port.DesignationCatalogueRepository;
import ca.vinaitsolution.vinafoodservice.referentiel.domaine.valeur.RoleCatalogue;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du port des désignations de catalogues (ST-13 bis), exécuté contre la doublure et contre PostgreSQL. */
public interface DesignationsContrat {

    RoleCatalogue SEXE = new RoleCatalogue("recette.allergene");

    DesignationCatalogueRepository designations();

    CatalogueRepository catalogues();

    @Test
    default void doitRemplacerLaDesignationDuRoleDansSonTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Catalogue premier = CatalogueFabrique.catalogue(locataire, "sexe-1");
        Catalogue second = CatalogueFabrique.catalogue(locataire, "sexe-2");
        catalogues().ajouter(premier);
        catalogues().ajouter(second);
        designations().enregistrer(new DesignationCatalogue(locataire, SEXE, premier.id()));

        // Act
        designations().enregistrer(new DesignationCatalogue(locataire, SEXE, second.id()));

        // Assert
        assertThat(designations().charger(locataire, SEXE)).get().extracting(DesignationCatalogue::catalogue).isEqualTo(second.id());
        assertThat(designations().charger(new LocataireId(UUID.randomUUID()), SEXE)).isEmpty();
    }

    @Test
    default void doitRetirerLaDesignation() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        Catalogue catalogue = CatalogueFabrique.catalogue(locataire, "sexe");
        catalogues().ajouter(catalogue);
        designations().enregistrer(new DesignationCatalogue(locataire, SEXE, catalogue.id()));

        // Act
        designations().retirer(locataire, SEXE);

        // Assert
        assertThat(designations().charger(locataire, SEXE)).isEmpty();
    }
}
