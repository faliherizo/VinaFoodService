package ca.vinaitsolution.vinafoodservice.securite;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Sous-ressources d'un patient d'un autre tenant (écart E-10) : 404 au code de chaque module, comme pour un patient inexistant,
 * au lieu d'une réponse vide qui confirmait l'existence d'une route utilisable.
 */
class SousRessourcesPatientTest extends IntegrationPostgres {

    private final UUID locataire = UUID.randomUUID();
    private final UUID patient = UUID.randomUUID();
    private final String voisin = Jetons.porteur(UUID.randomUUID(), "laboratoire.lire");

    @ParameterizedTest
    @CsvSource({"resultats,laboratoire.patient-introuvable"})
    void doitTaireLePatientDUnAutreTenant(String sousRessource, String code) throws Exception {
        // Arrange
        Jetons.inscrire(locataire);
        proprietaire().sql("INSERT INTO patient.patient (locataire_id, id, nom, prenom, nom_normalise, date_naissance, etat_identite) "
                + "VALUES (?, ?, 'Côté', 'Ève', 'COTE', DATE '1940-01-01', 'PROVISOIRE')").params(locataire, patient).update();

        // Act
        ResultActions reponse = mvc.perform(get("/api/v1/patients/" + patient + "/" + sousRessource).header(HttpHeaders.AUTHORIZATION, voisin));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value(code));
    }
}
