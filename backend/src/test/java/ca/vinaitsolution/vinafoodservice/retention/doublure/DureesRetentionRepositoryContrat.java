package ca.vinaitsolution.vinafoodservice.retention.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.retention.domaine.entite.DureesRetention;
import ca.vinaitsolution.vinafoodservice.retention.domaine.port.DureesRetentionRepository;
import ca.vinaitsolution.vinafoodservice.retention.domaine.valeur.CategorieRetention;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du dépôt des politiques, exécuté contre la doublure et contre Spring Data JPA (LSP, ADR 0009). */
public interface DureesRetentionRepositoryContrat {

    DureesRetentionRepository politiques();

    @Test
    default void doitRemplacerLaPolitiqueDuTenantSeulement() {
        // Arrange
        LocataireId locataire = new LocataireId(UUID.randomUUID());
        politiques().enregistrer(new DureesRetention(locataire, Map.of(CategorieRetention.NOTIFICATIONS, 90)));

        // Act
        politiques().enregistrer(new DureesRetention(locataire, Map.of(CategorieRetention.TRACES_MESSAGES, 30,
                CategorieRetention.CONSULTATIONS_SENSIBLES, 730)));

        // Assert
        assertThat(politiques().charger(locataire).durees()).isEqualTo(Map.of(CategorieRetention.TRACES_MESSAGES, 30,
                CategorieRetention.CONSULTATIONS_SENSIBLES, 730));
        assertThat(politiques().charger(new LocataireId(UUID.randomUUID())).durees()).isEmpty();
    }
}
