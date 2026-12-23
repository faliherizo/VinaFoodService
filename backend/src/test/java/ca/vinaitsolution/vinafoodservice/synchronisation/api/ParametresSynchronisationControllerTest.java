package ca.vinaitsolution.vinafoodservice.synchronisation.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Durée de vie hors ligne du tenant de bout en bout sur PostgreSQL réel (VF-40 ; ENF-15 ; ADR 0040, 0168) : lecture avec ses bornes,
 * remplacement sur la version lue, erreurs par champ, aucune écriture aveugle, fonction administrative refusée aux autres.
 */
class ParametresSynchronisationControllerTest extends IntegrationPostgres {

    private static final String PARAMETRES = "/api/v1/synchronisation/parametres";

    private UUID locataire;
    private String administratrice;

    @BeforeEach
    void preparer() {
        locataire = UUID.randomUUID();
        administratrice = Jetons.porteur(locataire, "synchronisation.parametrer", "synchronisation.synchroniser");
    }

    @Test
    void doitLireLaDureeParDefautAvecSesBornesALaVersionZero() throws Exception {
        // Act
        ResultActions reponse = envoyer(get(PARAMETRES), administratrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(header().string(HttpHeaders.ETAG, "\"0\""))
                .andExpect(jsonPath("$.dureeHorsLigneHeures").value(72)).andExpect(jsonPath("$.dureeMinimumHeures").value(1))
                .andExpect(jsonPath("$.dureeMaximumHeures").value(720)).andExpect(jsonPath("$.version").value(0));
    }

    @Test
    void doitRemplacerLaDureeSurLaVersionLuePuisLAppliquerAuxDonneesDuSite() throws Exception {
        // Act
        ResultActions reponse = envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"0\""), administratrice,
                "{\"dureeHorsLigneHeures\": 24}");

        // Assert
        reponse.andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(get(PARAMETRES), administratrice).andExpect(jsonPath("$.dureeHorsLigneHeures").value(24))
                .andExpect(header().string(HttpHeaders.ETAG, "\"1\""));
        envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"1\""), administratrice, "{\"dureeHorsLigneHeures\": 720}")
                .andExpect(status().isNoContent()).andExpect(header().string(HttpHeaders.ETAG, "\"2\""));
    }

    @Test
    void doitRefuserUneVersionDepasseeEnNommantLAuteur() throws Exception {
        // Arrange
        envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"0\""), administratrice, "{\"dureeHorsLigneHeures\": 24}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"0\""), administratrice,
                "{\"dureeHorsLigneHeures\": 12}");

        // Assert
        reponse.andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("commun.conflit.modification-concurrente"));
        envoyer(get(PARAMETRES), administratrice).andExpect(jsonPath("$.dureeHorsLigneHeures").value(24));
    }

    @Test
    void doitRapporterUneDureeHorsBornesSurSonChamp() throws Exception {
        // Act
        ResultActions horsBornes = envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"0\""), administratrice,
                "{\"dureeHorsLigneHeures\": 721}");

        // Assert
        horsBornes.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("dureeHorsLigneHeures"))
                .andExpect(jsonPath("$.erreurs[0].code").value("synchronisation.parametres.duree-invalide"));
        envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"0\""), administratrice, "{}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("dureeHorsLigneHeures"));
    }

    @Test
    void doitRefuserUnCorpsNul() throws Exception {
        // Act
        ResultActions corpsNul = envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"0\""), administratrice, "null");

        // Assert
        corpsNul.andExpect(status().isBadRequest());
    }

    @Test
    void doitExigerIfMatch() throws Exception {
        // Act
        ResultActions sansVersion = envoyer(put(PARAMETRES), administratrice, "{\"dureeHorsLigneHeures\": 24}");

        // Assert
        sansVersion.andExpect(status().isPreconditionRequired());
    }

    @Test
    void doitReserverLaDureeALAdministration() throws Exception {
        // Arrange
        String chef = Jetons.porteur(locataire, "synchronisation.synchroniser");

        // Act
        ResultActions lecture = envoyer(get(PARAMETRES), chef);

        // Assert
        lecture.andExpect(status().isForbidden());
        envoyer(put(PARAMETRES).header(HttpHeaders.IF_MATCH, "\"0\""), chef, "{\"dureeHorsLigneHeures\": 1}")
                .andExpect(status().isForbidden());
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }
}
