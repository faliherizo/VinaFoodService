package ca.vinaitsolution.vinafoodservice.catalogue.infrastructure;

import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PermissionCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.infrastructure.portee.adaptateur.PorteeCatalogueAdaptateur;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Portée du catalogue (ADR 0107) : ouverte sur tout le tenant ou au moins un site, fermée sur aucun site. */
class PorteeCatalogueAdaptateurTest {

    @Test
    void doitOuvrirLeCatalogueSurToutLeTenantOuAuMoinsUnSiteEtLeFermerSurAucun() {
        // Arrange
        List<PorteeCatalogueAdaptateur> portees = List.of(new PorteeCatalogueAdaptateur(permission -> Optional.empty()),
                new PorteeCatalogueAdaptateur(permission -> Optional.of(Set.of(UUID.randomUUID()))),
                new PorteeCatalogueAdaptateur(permission -> Optional.of(Set.of())));

        // Act
        List<Boolean> ouvertes = portees.stream().map(portee -> portee.estOuverte(PermissionCatalogue.LIRE)).toList();

        // Assert
        assertThat(ouvertes).containsExactly(true, true, false);
    }

    @Test
    void doitInterrogerLaPorteeDeLaPermissionDemandee() {
        // Arrange
        PorteeCatalogueAdaptateur portee = new PorteeCatalogueAdaptateur(permission -> "catalogue.ecrire".equals(permission)
                ? Optional.of(Set.of()) : Optional.empty());

        // Act
        boolean ecriture = portee.estOuverte(PermissionCatalogue.ECRIRE);

        // Assert
        assertThat(ecriture).isFalse();
    }
}
