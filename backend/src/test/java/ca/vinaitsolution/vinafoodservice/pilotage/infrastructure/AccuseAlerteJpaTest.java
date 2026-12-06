package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure;

import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.AccuseAlerteJpa;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Accusé en ajout seul : toujours une insertion, jamais une fusion (aucun UPDATE accordé sur la table). */
class AccuseAlerteJpaTest {

    @Test
    void doitToujoursSePresenterCommeNouveauSousSaCleComposee() {
        // Arrange
        AccuseAlerteJpa.Cle cle = new AccuseAlerteJpa.Cle(UUID.randomUUID(), UUID.randomUUID());

        // Act
        AccuseAlerteJpa accuse = new AccuseAlerteJpa(cle, new AccuseAlerteJpa.Accuse("ECART:PERTES:x:2026-12-05", UUID.randomUUID(),
                "VUE", null), new AccuseAlerteJpa.Trace("chef", Instant.EPOCH));

        // Assert
        assertThat(accuse.isNew()).isTrue();
        assertThat(accuse.getId()).isEqualTo(cle);
    }
}
