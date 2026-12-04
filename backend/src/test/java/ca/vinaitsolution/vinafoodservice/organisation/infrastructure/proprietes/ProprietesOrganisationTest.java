package ca.vinaitsolution.vinafoodservice.organisation.infrastructure.proprietes;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/** Fuseau par défaut de la plateforme (VF-01a, grille A05) : un réglage invalide empêche le démarrage. */
class ProprietesOrganisationTest {

    @Test
    void doitFournirLeFuseauParDefautConfigure() {
        // Act
        ProprietesOrganisation proprietes = new ProprietesOrganisation("America/Toronto");

        // Assert
        assertThat(proprietes.fuseau().zone()).isEqualTo(ZoneId.of("America/Toronto"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"UTC", "Etc/GMT+5", "Inconnu/Ville"})
    void doitEmpecherLeDemarrageAvecUnFuseauInvalide(String fuseau) {
        // Act & Assert
        assertThatExceptionOfType(ValidationEchouee.class).isThrownBy(() -> new ProprietesOrganisation(fuseau));
    }
}
