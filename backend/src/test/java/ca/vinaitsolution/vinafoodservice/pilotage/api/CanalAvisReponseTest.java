package ca.vinaitsolution.vinafoodservice.pilotage.api;

import ca.vinaitsolution.vinafoodservice.pilotage.api.dto.CanalAvisReponse;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Trace du canal de mes avis (VF-59) : l'adresse nominative n'y paraît jamais. */
class CanalAvisReponseTest {

    @Test
    void doitMasquerLAdresseDansUneTrace() {
        // Arrange
        CanalAvisReponse reponse = new CanalAvisReponse("chef@exemple.ca", true, null, null, "fr-CA", 4);

        // Act
        String trace = reponse.toString();

        // Assert
        assertThat(trace).isEqualTo("CanalAvisReponse[adresse=***, courriel=true]");
    }
}
