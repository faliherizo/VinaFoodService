package ca.vinaitsolution.vinafoodservice.securite;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Frontière des requêtes sur la chaîne réelle (écarts des tests de pénétration du 25 novembre 2026) : page démesurée (E-07), date
 * invraisemblable (E-08, E-17), élément nul dans une liste (E-09), page d'erreur en accès direct (E-13), corps YAML (E-18). Chaque
 * refus est un 4xx au format RFC 9457, jamais une erreur 500.
 */
class FrontieresRequeteTest extends IntegrationPostgres {

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "identite.lire", "identite.administrer");
    private final String conseillere = Jetons.porteur(locataire, "patient.lire", "patient.creer", "parcours.lire");

    private ResultActions lire(String chemin, String jeton) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(String chemin, String jeton, MediaType type, String corps) throws Exception {
        return mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, jeton).contentType(type).content(corps));
    }

    @Test
    void doitRefuserUnePageDemesuree() throws Exception {
        // Act
        ResultActions reponse = lire("/api/v1/acces/utilisateurs?page=2147483647", administrateur);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("page"));
    }

    @Test
    void doitAdmettreLaDernierePageAutorisee() throws Exception {
        // Act
        ResultActions reponse = lire("/api/v1/acces/utilisateurs?page=100000&taille=100", administrateur);

        // Assert
        reponse.andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"+999999999-12-31", "-999999999-01-01", "1799-12-31", "2201-01-01"})
    void doitRefuserUneDateInvraisemblableEnParametre(String date) throws Exception {
        // Act
        ResultActions reponse = lire("/api/v1/parcours/readmissions?installationId=" + UUID.randomUUID() + "&debut=" + date + "&fin=2026-10-31", conseillere);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
    }

    @ParameterizedTest
    @ValueSource(strings = {"-999999999-01-01", "1799-12-31"})
    void doitRefuserUneDateDeNaissanceInvraisemblable(String date) throws Exception {
        // Act
        ResultActions reponse = envoyer("/api/v1/patients", conseillere, MediaType.APPLICATION_JSON, "{\"nom\": \"Tremblay\", "
                + "\"prenom\": \"Jeanne\", \"dateNaissance\": \"" + date + "\", \"identifiants\": []}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.code").value("commun.requete.illisible"));
    }

    @Test
    void doitIgnorerUnElementNulDansUneListe() throws Exception {
        // Act
        ResultActions reponse = envoyer("/api/v1/acces/roles", administrateur, MediaType.APPLICATION_JSON,
                "{\"code\": \"lecteur\", \"nom\": \"Lecteur\", \"permissions\": [null]}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("permissions"));
    }

    @Test
    void doitFermerLaPageDErreurEnAccesDirect() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get("/error"));

        // Assert
        reponse.andExpect(status().isUnauthorized());
    }

    @Test
    void doitRefuserUnCorpsYaml() throws Exception {
        // Act
        ResultActions reponse = envoyer("/api/v1/acces/roles", administrateur, MediaType.parseMediaType("application/yaml"),
                "code: lecteur\nnom: Lecteur\npermissions: [identite.lire]\n");

        // Assert
        reponse.andExpect(status().isUnsupportedMediaType());
    }
}
