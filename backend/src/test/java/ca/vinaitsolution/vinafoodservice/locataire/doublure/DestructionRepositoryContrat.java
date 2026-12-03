package ca.vinaitsolution.vinafoodservice.locataire.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.entite.DemandeDestruction;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.DestructionRepository;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Contrat du registre des destructions, exécuté contre la doublure et contre Spring Data JPA (LSP). */
public interface DestructionRepositoryContrat {

    DestructionRepository destructions();

    /** Tenant inscrit au registre (la demande le référence). */
    LocataireId tenantInscrit();

    @Test
    default void doitConserverLaDemandePuisSonAttestation() {
        // Arrange
        LocataireId locataire = tenantInscrit();
        destructions().ajouter(DestructionFabrique.demandee(locataire));
        DemandeDestruction demande = destructions().charger(locataire).orElseThrow();
        demande.attester(DestructionFabrique.attestation());

        // Act
        destructions().attester(demande);

        // Assert
        assertThat(destructions().charger(locataire)).get().satisfies(lue -> {
            assertThat(lue.demande()).isEqualTo(DestructionFabrique.demandee(locataire).demande());
            assertThat(lue.attestation()).contains(DestructionFabrique.attestation());
            assertThat(lue.attestation().orElseThrow().effacement().decompte()).isEqualTo(Map.of("alerte.alerte", 2L, "patient.patient", 3L));
        });
        assertThat(destructions().charger(new LocataireId(UUID.randomUUID()))).isEmpty();
    }

    @Test
    default void doitRendreUneDemandeNonExecuteeSansAttestation() {
        // Arrange
        LocataireId locataire = tenantInscrit();

        // Act
        destructions().ajouter(DestructionFabrique.demandee(locataire));

        // Assert
        assertThat(destructions().charger(locataire)).get().satisfies(lue -> assertThat(lue.attestation()).isEmpty());
    }
}
