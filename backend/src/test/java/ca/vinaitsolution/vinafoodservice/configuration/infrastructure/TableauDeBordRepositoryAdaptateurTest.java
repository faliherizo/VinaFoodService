package ca.vinaitsolution.vinafoodservice.configuration.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;
import ca.vinaitsolution.vinafoodservice.configuration.doublure.TableauDeBordRepositoryContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du tableau de bord contre Spring Data JPA et PostgreSQL ; un indicateur retiré du code est ignoré à la lecture. */
class TableauDeBordRepositoryAdaptateurTest extends IntegrationPostgres implements TableauDeBordRepositoryContrat {

    @Autowired
    private TableauDeBordRepository tableaux;

    @Override
    public TableauDeBordRepository tableaux() {
        return tableaux;
    }

    @Test
    void doitIgnorerUnIndicateurRetireDuCode() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO configuration.tableau_de_bord (locataire_id, indicateurs) VALUES (:l, '[\"RETIRE\", \"CYCLES_EN_VALIDATION\"]')")
                .param("l", locataire).update();

        // Act
        Optional<TableauDeBord> tableau = tableaux.charger(new LocataireId(locataire));

        // Assert
        assertThat(tableau).get().satisfies(lu -> assertThat(lu.indicateurs()).extracting(Enum::name).containsExactly("CYCLES_EN_VALIDATION"));
    }

    @Test
    void doitIgnorerUneCompositionDevenueVide() {
        // Arrange
        UUID locataire = UUID.randomUUID();
        proprietaire().sql("INSERT INTO configuration.tableau_de_bord (locataire_id, indicateurs) VALUES (:l, '[\"RETIRE\"]')")
                .param("l", locataire).update();

        // Act
        Optional<TableauDeBord> tableau = tableaux.charger(new LocataireId(locataire));

        // Assert
        assertThat(tableau).isEmpty();
    }
}
