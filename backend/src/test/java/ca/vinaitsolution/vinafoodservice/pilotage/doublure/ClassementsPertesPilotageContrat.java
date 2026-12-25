package ca.vinaitsolution.vinafoodservice.pilotage.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.application.port.ClassementsPertesPilotage;
import ca.vinaitsolution.vinafoodservice.production.application.port.ProductionPubliee;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Contrat du port {@link ClassementsPertesPilotage}, exécuté contre la doublure mémoire et contre PostgreSQL (LSP, VF-98) : libellés
 * des valeurs du catalogue que le tenant a désigné pour le rôle publié par la production, dans la langue demandée, sinon en fr-CA.
 */
public interface ClassementsPertesPilotageContrat {

    ClassementsPertesPilotage classements();

    /** Un tenant neuf, sans catalogue désigné. */
    LocataireId tenant();

    /** Désigne pour le rôle un catalogue qui porte ces valeurs (identifiant → libellés par langue, fr-CA toujours présent). */
    void designer(LocataireId locataire, String role, Map<UUID, Map<String, String>> valeurs);

    @Test
    default void doitNommerLesCausesDuCatalogueDesigneDansLaLangueDemandee() {
        // Arrange
        LocataireId locataire = tenant();
        UUID refus = UUID.randomUUID();
        designer(locataire, ProductionPubliee.ROLE_CAUSES_PERTE, Map.of(refus, Map.of("fr-CA", "Refus des usagers",
                "en-CA", "Users refused")));

        // Act
        Map<UUID, String> causes = classements().causes(locataire, "en-CA");

        // Assert
        assertThat(causes).containsExactlyEntriesOf(Map.of(refus, "Users refused"));
    }

    @Test
    default void doitNommerLesCategoriesEnFrancaisQuandLaLangueManque() {
        // Arrange
        LocataireId locataire = tenant();
        UUID retours = UUID.randomUUID();
        designer(locataire, ProductionPubliee.ROLE_CATEGORIES_PERTE, Map.of(retours, Map.of("fr-CA", "Retours de cabarets")));

        // Act
        Map<UUID, String> categories = classements().categories(locataire, "en-CA");

        // Assert
        assertThat(categories).containsExactlyEntriesOf(Map.of(retours, "Retours de cabarets"));
    }

    @Test
    default void doitNeNommerAucuneCauseSansCatalogueDesignePourLesCauses() {
        // Arrange
        LocataireId locataire = tenant();
        designer(locataire, ProductionPubliee.ROLE_CATEGORIES_PERTE, Map.of(UUID.randomUUID(), Map.of("fr-CA", "Production")));

        // Act
        Map<UUID, String> causes = classements().causes(locataire, "fr-CA");

        // Assert
        assertThat(causes).isEmpty();
    }

    @Test
    default void doitNeRienNommerDUnAutreTenant() {
        // Arrange
        designer(tenant(), ProductionPubliee.ROLE_CATEGORIES_PERTE, Map.of(UUID.randomUUID(), Map.of("fr-CA", "Production")));

        // Act
        Map<UUID, String> categories = classements().categories(tenant(), "fr-CA");

        // Assert
        assertThat(categories).isEmpty();
    }
}
