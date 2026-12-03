package ca.vinaitsolution.vinafoodservice.commun.infrastructure.identifiant;

import ca.vinaitsolution.vinafoodservice.commun.infrastructure.identifiant.adaptateur.GenerateurIdentifiantUuidAdaptateur;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class GenerateurIdentifiantUuidAdaptateurTest {

    @Test
    void doitProduireDesIdentifiantsAleatoiresDeVersionQuatre() {
        // Arrange
        GenerateurIdentifiantUuidAdaptateur generateur = new GenerateurIdentifiantUuidAdaptateur();

        // Act
        UUID identifiant = generateur.nouveau();

        // Assert
        assertThat(identifiant.version()).isEqualTo(4);
        assertThat(identifiant).isNotEqualTo(generateur.nouveau());
    }
}
