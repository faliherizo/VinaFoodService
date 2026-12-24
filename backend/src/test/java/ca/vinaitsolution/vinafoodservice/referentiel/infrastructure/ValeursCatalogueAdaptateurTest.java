package ca.vinaitsolution.vinafoodservice.referentiel.infrastructure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.referentiel.application.port.ValeursCatalogue;
import ca.vinaitsolution.vinafoodservice.referentiel.application.vue.ValeurCatalogueVue;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Résolution publiée aux autres modules, par identifiant de catalogue (MT-04, règle 7 ; ST-01 bis, règle 5). */
class ValeursCatalogueAdaptateurTest extends IntegrationPostgres {

    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private final UUID tenant = UUID.randomUUID();
    private final LocataireId locataire = new LocataireId(tenant);
    private final String administrateur = Jetons.porteur(tenant, "referentiel.lire", "referentiel.administrer");

    @Autowired
    private ValeursCatalogue valeurs;

    private String catalogue;
    private String sesame;

    @BeforeEach
    void configurer() throws Exception {
        catalogue = creer(CATALOGUES, "{\"code\": \"allergene\", \"libelles\": {\"fr-CA\": \"Allergènes alimentaires\"}}");
        sesame = creer(CATALOGUES + "/" + catalogue + "/valeurs", "{\"code\": \"SESAME\", \"libelles\": {\"fr-CA\": \"SESAME\"}, "
                + "\"ordre\": 1, \"effetDu\": \"2020-01-01\"}");
        creer(CATALOGUES + "/" + catalogue + "/correspondances", "{\"systemeSource\": \"FOURN-A\", \"codeSource\": \"SES-1\", "
                + "\"valeurId\": \"" + sesame + "\", \"effetDu\": \"2020-01-01\"}");
    }

    @Test
    void doitResoudreLeCodeDuSystemeSource() {
        // Act
        Optional<ValeurCatalogueVue> valeur = valeurs.resoudre(locataire, catalogue, "FOURN-A", "SES-1");

        // Assert
        assertThat(valeur).get().extracting(vue -> vue.id().toString()).isEqualTo(sesame);
    }

    @Test
    void doitResoudreEncoreUneCorrespondanceVersUneValeurSuspendue() throws Exception {
        // Arrange
        suspendre(sesame);

        // Act
        Optional<ValeurCatalogueVue> valeur = valeurs.resoudre(locataire, catalogue, "FOURN-A", "SES-1");

        // Assert
        assertThat(valeur).get().satisfies(vue -> {
            assertThat(vue.id().toString()).isEqualTo(sesame);
            assertThat(vue.estSuspendue()).isTrue();
        });
    }

    @Test
    void doitPublierUneValeurSuspendueCommeNonProposee() throws Exception {
        // Arrange
        suspendre(sesame);

        // Act
        List<ValeurCatalogueVue> publiees = valeurs.valeurs(locataire, catalogue);

        // Assert
        assertThat(publiees).singleElement().satisfies(vue -> {
            assertThat(vue.estEnVigueur()).isFalse();
            assertThat(vue.estSuspendue()).isTrue();
        });
    }

    @Test
    void doitPublierUneValeurActiveCommeProposee() {
        // Act
        List<ValeurCatalogueVue> publiees = valeurs.valeurs(locataire, catalogue);

        // Assert
        assertThat(publiees).singleElement().satisfies(vue -> {
            assertThat(vue.estEnVigueur()).isTrue();
            assertThat(vue.estSuspendue()).isFalse();
        });
    }

    @Test
    void doitRendreSansCorrespondancePourUnCatalogueInconnu() {
        // Act
        Optional<ValeurCatalogueVue> valeur = valeurs.resoudre(locataire, UUID.randomUUID().toString(), "FOURN-A", "SES-1");

        // Assert
        assertThat(valeur).isEmpty();
    }

    @Test
    void doitRendreSansCorrespondancePourUnCodeHorsFormat() {
        // Act
        Optional<ValeurCatalogueVue> valeur = valeurs.resoudre(locataire, catalogue, "FOURN-A", "M".repeat(101));

        // Assert
        assertThat(valeur).isEmpty();
    }

    @Test
    void doitRendreSansCorrespondanceDansUnAutreTenant() {
        // Act
        Optional<ValeurCatalogueVue> valeur = valeurs.resoudre(new LocataireId(UUID.randomUUID()), catalogue, "FOURN-A", "SES-1");

        // Assert
        assertThat(valeur).isEmpty();
    }

    private void suspendre(String valeur) throws Exception {
        mvc.perform(post(CATALOGUES + "/" + catalogue + "/valeurs/" + valeur + "/suspension")
                .header(HttpHeaders.AUTHORIZATION, administrateur)).andExpect(status().isNoContent());
    }

    private String creer(String chemin, String corps) throws Exception {
        String reponse = mvc.perform(post(chemin).header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(corps)).andExpect(status().isCreated()).andReturn()
                .getResponse().getContentAsString();
        return JsonPath.read(reponse, "$.id");
    }
}
