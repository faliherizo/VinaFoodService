package ca.vinaitsolution.vinafoodservice.locataire.api;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.locataire.domaine.port.ReleveLicencesRepository;
import ca.vinaitsolution.vinafoodservice.locataire.doublure.RelevesLicencesContrat;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;
import java.util.stream.IntStream;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Historique des licences du tenant et de la console de la plateforme, sur la chaîne de sécurité réelle (VF-32, CA-5 à CA-7). */
class RelevesLicencesControllerTest extends IntegrationPostgres {

    private static final String TENANT = "/api/v1/licences/releves";

    private final UUID locataire = UUID.randomUUID();
    private final String administratrice = Jetons.porteur(locataire, "licences.lire");
    private final String operateur = Jetons.porteurPlateforme("plateforme.locataires.lire");

    @Autowired
    private ReleveLicencesRepository releves;

    @BeforeEach
    void releverTroisJours() {
        Jetons.inscrire(locataire);
        IntStream.range(0, 3).forEach(jour -> releves.ajouter(RelevesLicencesContrat.releve(new LocataireId(locataire), jour, 10L + jour)));
    }

    private static String plateforme(UUID tenant) {
        return "/api/v1/plateforme/locataires/" + tenant + "/licences/releves";
    }

    private ResultActions lire(String adresse, String jeton) throws Exception {
        return mvc.perform(get(adresse).header(HttpHeaders.AUTHORIZATION, jeton));
    }

    @Test
    void doitRendreLesRelevesDuTenantLesPlusRecentsDAbord() throws Exception {
        // Act
        ResultActions reponse = lire(TENANT, administratrice);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].utilisateursActifs").value(contains(12, 11, 10)))
                .andExpect(jsonPath("$.elements[0].jour").value("2026-03-03")).andExpect(jsonPath("$.elements[0].sitesActifs").value(2))
                .andExpect(jsonPath("$.elements[0].locataireId").doesNotExist());
    }

    @Test
    void doitFiltrerEntreDeuxJoursInclus() throws Exception {
        // Act
        ResultActions reponse = lire(TENANT + "?du=2026-03-02&au=2026-03-02", administratrice);

        // Assert
        reponse.andExpect(jsonPath("$.elements[*].jour").value(contains("2026-03-02")));
    }

    @Test
    void doitRefuserUnIntervalleInverseEnNommantLeChamp() throws Exception {
        // Act
        ResultActions reponse = lire(TENANT + "?du=2026-03-03&au=2026-03-01", administratrice);

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("du"));
    }

    @Test
    void doitRefuserUneDateIllisible() throws Exception {
        // Act
        ResultActions reponse = lire(TENANT + "?du=hier", administratrice);

        // Assert
        reponse.andExpect(status().isBadRequest());
    }

    @Test
    void doitNeRienRendreDUnAutreTenant() throws Exception {
        // Arrange
        UUID autre = UUID.randomUUID();
        Jetons.inscrire(autre);

        // Act
        ResultActions reponse = lire(TENANT, Jetons.porteur(autre, "licences.lire"));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements").isEmpty());
    }

    @Test
    void doitRefuserUneSessionSansLaPermission() throws Exception {
        // Act
        ResultActions reponse = lire(TENANT, Jetons.porteur(locataire, "catalogue.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserUnJetonDePlateformeSurLaRouteDuTenant() throws Exception {
        // Act
        ResultActions reponse = lire(TENANT, Jetons.porteurPlateforme("plateforme.locataires.lire", "licences.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRendreLesRelevesDuTenantDesigneALaPlateforme() throws Exception {
        // Act
        ResultActions reponse = lire(plateforme(locataire) + "?taille=2", operateur);

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.elements[*].utilisateursActifs").value(contains(12, 11)));
    }

    @Test
    void doitRendre404PourUnTenantInconnuDeLaPlateforme() throws Exception {
        // Act
        ResultActions reponse = lire(plateforme(UUID.randomUUID()), operateur);

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitRefuserUnJetonDeTenantSurLaRouteDeLaPlateforme() throws Exception {
        // Act
        ResultActions reponse = lire(plateforme(locataire), Jetons.porteur(locataire, "licences.lire", "plateforme.locataires.lire"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }
}
