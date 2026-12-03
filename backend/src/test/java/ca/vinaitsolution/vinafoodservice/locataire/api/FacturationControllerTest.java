package ca.vinaitsolution.vinafoodservice.locataire.api;

import ca.vinaitsolution.vinafoodservice.locataire.doublure.LocataireFabrique;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MT-10 c sur la chaîne de sécurité réelle : tarif et taxe saisis, calcul de la période (CA-1), validation figée (CA-2, CA-3), export
 * CSV et XLSX (CA-3), refus de saisie (CA-4) et d'un jeton de tenant (CA-5).
 */
class FacturationControllerTest extends IntegrationPostgres {

    private static final String PLATEFORME = "/api/v1/plateforme";
    private static final String PERIODE = "2026-11";

    private final UUID locataire = UUID.randomUUID();
    private final String utilisateur = Jetons.porteur(locataire, "integration.lire");
    private final String operateur = Jetons.porteurPlateforme("plateforme.locataires.lire", "plateforme.locataires.administrer",
            "plateforme.offres.lire", "plateforme.offres.administrer", "plateforme.facturation.lire", "plateforme.facturation.administrer");
    private final String codeTaxe = "T" + UUID.randomUUID().toString().substring(0, 8);

    private ResultActions envoyer(String chemin, String corps) throws Exception {
        return mvc.perform(post(PLATEFORME + chemin).header(HttpHeaders.AUTHORIZATION, operateur).contentType(MediaType.APPLICATION_JSON)
                .content(corps));
    }

    private String abonnerLeTenant() throws Exception {
        String offre = JsonPath.read(envoyer("/offres", "{\"code\": \"" + LocataireFabrique.codeUnique() + "\", \"nom\": \"Essentielle\", "
                + "\"modulesInclus\": [\"integration\"], \"modulesOptionnels\": [\"laboratoire\"], \"licencesIncluses\": 0}")
                .andReturn().getResponse().getContentAsString(), "$.id");
        envoyer("/offres/" + offre + "/tarif", "{\"abonnement\": 1000, \"licenceEnSus\": 12.5, \"modules\": {\"laboratoire\": 100}}")
                .andExpect(status().isNoContent());
        envoyer("/locataires/" + locataire + "/abonnement", "{\"offre\": \"" + offre + "\"}").andExpect(status().isNoContent());
        envoyer("/taxes", "{\"code\": \"" + codeTaxe + "\", \"libelle\": \"Taxe d'essai\", \"taux\": 5, \"ordre\": 1, \"estActive\": true}")
                .andExpect(status().isCreated());
        envoyer("/prefactures/calcul", "{\"periode\": \"" + PERIODE + "\"}").andExpect(status().isOk());
        return JsonPath.<List<String>>read(mvc.perform(get(PLATEFORME + "/prefactures").param("periode", PERIODE)
                .header(HttpHeaders.AUTHORIZATION, operateur)).andReturn().getResponse().getContentAsString(),
                "$[?(@.locataire == '" + locataire + "')].id").getFirst();
    }

    @Test
    void doitCalculerLaPrefactureDuTenantAvecSonAbonnementSesLicencesEtSesTaxes() throws Exception {
        // Arrange
        abonnerLeTenant();

        // Act
        ResultActions reponse = mvc.perform(get(PLATEFORME + "/prefactures").param("periode", PERIODE).header(HttpHeaders.AUTHORIZATION, operateur));

        // Assert
        String filtre = "$[?(@.locataire == '" + locataire + "')]";
        reponse.andExpect(status().isOk()).andExpect(jsonPath(filtre + ".lignes[0].type").value("ABONNEMENT"))
                .andExpect(jsonPath(filtre + ".lignes[1].type").value("LICENCES_EN_SUS"))
                .andExpect(jsonPath(filtre + ".lignes[1].quantite").value(1))
                .andExpect(jsonPath(filtre + ".sousTotal").value(1012.5))
                .andExpect(jsonPath(filtre + ".taxes[*].code", hasItem(codeTaxe)));
    }

    @Test
    void doitValiderUneFoisPuisExporterEnCsvEtEnXlsx() throws Exception {
        // Arrange
        String prefacture = abonnerLeTenant();

        // Act
        ResultActions reponse = envoyer("/prefactures/" + prefacture + "/validation", "{}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer("/prefactures/" + prefacture + "/validation", "{}").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("locataire.prefacture.deja-validee"));
        String csv = new String(mvc.perform(get(PLATEFORME + "/prefactures/export").param("periode", PERIODE).param("format", "csv")
                .header(HttpHeaders.AUTHORIZATION, operateur)).andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, containsString("prefactures-2026-11.csv")))
                .andReturn().getResponse().getContentAsByteArray(), StandardCharsets.UTF_8);
        assertThat(csv).contains("\"Abonnement\"", "\"1000.00\"", "\"Taxe d'essai\"");
        byte[] xlsx = mvc.perform(get(PLATEFORME + "/prefactures/export").param("periode", PERIODE).param("format", "xlsx")
                .header(HttpHeaders.AUTHORIZATION, operateur)).andExpect(status().isOk()).andReturn().getResponse().getContentAsByteArray();
        assertThat(new String(xlsx, 0, 2, StandardCharsets.US_ASCII)).isEqualTo("PK");
    }

    @Test
    void doitListerEtModifierLesTaxes() throws Exception {
        // Arrange
        String taxe = JsonPath.read(envoyer("/taxes", "{\"code\": \"" + codeTaxe + "\", \"libelle\": \"TPS\", \"taux\": 5, \"ordre\": 1, "
                + "\"estActive\": false}").andReturn().getResponse().getContentAsString(), "$.id");

        // Act
        ResultActions reponse = envoyer("/taxes/" + taxe, "{\"libelle\": \"TVQ\", \"taux\": 9.975, \"ordre\": 2, \"estActive\": false}");

        // Assert
        reponse.andExpect(status().isNoContent());
        mvc.perform(get(PLATEFORME + "/taxes").header(HttpHeaders.AUTHORIZATION, operateur))
                .andExpect(jsonPath("$[?(@.code == '" + codeTaxe + "')].taux").value(9.975));
    }

    @Test
    void doitRefuserUnTarifUnTauxEtUnFormatInvalides() throws Exception {
        // Act
        ResultActions reponse = envoyer("/taxes", "{\"code\": \"" + codeTaxe + "\", \"libelle\": \"TPS\", \"taux\": 101, \"ordre\": 1}");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].code").value("locataire.taxe.taux-invalide"));
        envoyer("/offres/" + UUID.randomUUID() + "/tarif", "{\"abonnement\": -1, \"licenceEnSus\": 0}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("abonnement"));
        mvc.perform(get(PLATEFORME + "/prefactures/export").param("periode", PERIODE).param("format", "pdf")
                .header(HttpHeaders.AUTHORIZATION, operateur)).andExpect(status().isBadRequest());
    }

    @Test
    void doitRefuserLaFacturationAUnJetonDeTenant() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(PLATEFORME + "/prefactures").param("periode", PERIODE).header(HttpHeaders.AUTHORIZATION, utilisateur));

        // Assert
        reponse.andExpect(status().isForbidden());
        mvc.perform(get(PLATEFORME + "/taxes").header(HttpHeaders.AUTHORIZATION, utilisateur)).andExpect(status().isForbidden());
    }
}
