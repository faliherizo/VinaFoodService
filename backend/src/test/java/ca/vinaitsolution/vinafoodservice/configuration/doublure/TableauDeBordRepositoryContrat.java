package ca.vinaitsolution.vinafoodservice.configuration.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du dépôt des tableaux de bord, exécuté contre la doublure et contre Spring Data JPA (LSP, ADR 0009). */
public interface TableauDeBordRepositoryContrat {

    TableauDeBordRepository tableaux();

    @Test
    default void doitRemplacerLaCompositionDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        tableaux().enregistrer(new TableauDeBord(locataire, List.of(IndicateurTableau.CYCLES_EN_VALIDATION)));

        // Act
        tableaux().enregistrer(new TableauDeBord(locataire, List.of(IndicateurTableau.COMMANDES_A_VALIDER, IndicateurTableau.VALEUR_INVENTAIRE)));

        // Assert
        assertThat(tableaux().charger(locataire)).get().extracting(TableauDeBord::indicateurs)
                .isEqualTo(List.of(IndicateurTableau.COMMANDES_A_VALIDER, IndicateurTableau.VALEUR_INVENTAIRE));
        assertThat(tableaux().charger(new LocataireId(UUID.randomUUID()))).isEqualTo(Optional.empty());
    }
}
