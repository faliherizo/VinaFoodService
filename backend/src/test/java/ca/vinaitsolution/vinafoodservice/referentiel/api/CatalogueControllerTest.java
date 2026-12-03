package ca.vinaitsolution.vinafoodservice.referentiel.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** MT-04 de bout en bout sur PostgreSQL réel : catalogues et valeurs (CA-1 à CA-3, CA-8, CA-9). */
class CatalogueControllerTest extends IntegrationPostgres {

    static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    static final String PRECAUTIONS = "{\"code\": \"type-precaution\", \"libelles\": {\"fr-CA\": \"Types de précaution\", "
            + "\"en-CA\": \"Precaution types\"}}";
    static final String CONTACT = "{\"code\": \"CONTACT\", \"libelles\": {\"fr-CA\": \"Précautions contact\"}, "
            + "\"ordre\": 2, \"effetDu\": \"2020-01-01\"}";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "referentiel.lire", "referentiel.administrer");

    @Test
    void doitListerLeCatalogueCree() throws Exception {
        // Arrange
        String id = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = mvc.perform(get(CATALOGUES).header(HttpHeaders.AUTHORIZATION, administrateur));

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(id))
                .andExpect(jsonPath("$[0].code").value("type-precaution"))
                .andExpect(jsonPath("$[0].libelles.en-CA").value("Precaution types"));
    }

    @Test
    void doitIndiquerLEmplacementDuCatalogueCree() throws Exception {
        // Act
        ResultActions reponse = envoyer(post(CATALOGUES), PRECAUTIONS);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION,
                CATALOGUES + "/" + JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id")));
    }

    @Test
    void doitRefuserUnCodeDeCatalogueDejaUtilise() throws Exception {
        // Arrange
        idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = envoyer(post(CATALOGUES), PRECAUTIONS);

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("referentiel.catalogue.code-deja-utilise"));
    }

    @Test
    void doitListerEnVigueurLaValeurAjoutee() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));

        // Act
        ResultActions reponse = lire(valeurs(catalogue) + "?enVigueurLe=2026-06-01");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].id").value(valeur))
                .andExpect(jsonPath("$.elements[0].catalogueId").value(catalogue))
                .andExpect(jsonPath("$.elements[0].code").value("CONTACT"))
                .andExpect(jsonPath("$.elements[0].libelles.fr-CA").value("Précautions contact"))
                .andExpect(jsonPath("$.elements[0].ordre").value(2))
                .andExpect(jsonPath("$.elements[0].effetDu").value("2020-01-01"))
                .andExpect(jsonPath("$.elements[0].estEnVigueur").value(true));
    }

    @Test
    void doitIndiquerLEmplacementDeLaValeurCreee() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = envoyer(post(valeurs(catalogue)), CONTACT);

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION, valeurs(catalogue) + "/"
                + JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id")));
    }

    @Test
    void doitRefuserUnCodeDeValeurDejaUtiliseDansLeCatalogue() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        idCree(envoyer(post(valeurs(catalogue)), CONTACT));

        // Act
        ResultActions reponse = envoyer(post(valeurs(catalogue)), CONTACT);

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("referentiel.valeur.code-deja-utilise"));
    }

    @Test
    void doitAccepterLeMemeCodeDeValeurDansUnAutreCatalogue() throws Exception {
        // Arrange
        idCree(envoyer(post(valeurs(idCree(envoyer(post(CATALOGUES), PRECAUTIONS)))), CONTACT));
        String autre = idCree(envoyer(post(CATALOGUES), "{\"code\": \"motif-isolement\", \"libelles\": "
                + "{\"fr-CA\": \"Motifs\"}}"));

        // Act
        ResultActions reponse = envoyer(post(valeurs(autre)), CONTACT);

        // Assert
        reponse.andExpect(status().isCreated());
    }

    @Test
    void doitRangerUneValeurSansOrdreEnTeteEtEnVigueurAujourdhui() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        idCree(envoyer(post(valeurs(catalogue)), "{\"code\": \"AIR\", \"libelles\": {\"fr-CA\": \"Aériennes\"}}"));

        // Act
        ResultActions reponse = lire(valeurs(catalogue));

        // Assert
        reponse.andExpect(jsonPath("$.elements[0].code").value("AIR"))
                .andExpect(jsonPath("$.elements[0].ordre").value(0))
                .andExpect(jsonPath("$.elements[0].estEnVigueur").value(true))
                .andExpect(jsonPath("$.elements[1].code").value("CONTACT"));
    }

    @Test
    void doitPaginerLesValeurs() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        idCree(envoyer(post(valeurs(catalogue)), "{\"code\": \"AIR\", \"libelles\": {\"fr-CA\": \"Aériennes\"}}"));

        // Act
        ResultActions reponse = lire(valeurs(catalogue) + "?page=2&taille=1");

        // Assert
        reponse.andExpect(jsonPath("$.elements", hasSize(1)))
                .andExpect(jsonPath("$.elements[0].code").value("CONTACT"))
                .andExpect(jsonPath("$.page").value(2))
                .andExpect(jsonPath("$.taille").value(1))
                .andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void doitRefuserUneTailleDePageExcessive() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = lire(valeurs(catalogue) + "?taille=101");

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("taille"));
    }

    @Test
    void doitGarderDansLHistoriqueUneValeurRetiree() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        envoyer(post(valeurs(catalogue) + "/" + valeur + "/retrait"), "{\"date\": \"2026-01-01\"}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(valeurs(catalogue));

        // Assert
        reponse.andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.elements[0].effetAu").value("2026-01-01"))
                .andExpect(jsonPath("$.elements[0].estEnVigueur").value(false));
    }

    @Test
    void doitExclureUneValeurRetireeDesValeursEnVigueur() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        envoyer(post(valeurs(catalogue) + "/" + valeur + "/retrait"), "{\"date\": \"2026-01-01\"}");

        // Act
        ResultActions reponse = lire(valeurs(catalogue) + "?enVigueurLe=2026-06-01");

        // Assert
        reponse.andExpect(jsonPath("$.total").value(0)).andExpect(jsonPath("$.elements", hasSize(0)));
    }

    @Test
    void doitRefuserDeRetirerDeuxFoisUneValeur() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        envoyer(post(valeurs(catalogue) + "/" + valeur + "/retrait"), "{\"date\": \"2026-01-01\"}");

        // Act
        ResultActions reponse = envoyer(post(valeurs(catalogue) + "/" + valeur + "/retrait"), "{\"date\": \"2026-02-01\"}");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("referentiel.valeur.retiree"));
    }

    @Test
    void doitExigerUneDateDeRetrait() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));

        // Act
        ResultActions reponse = envoyer(post(valeurs(catalogue) + "/" + valeur + "/retrait"), "{}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("date"))
                .andExpect(jsonPath("$.erreurs[0].code").value("referentiel.valeur.date-requise"));
    }

    @Test
    void doitModifierLibellesEtOrdreDUneValeur() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        envoyer(put(valeurs(catalogue) + "/" + valeur), "{\"libelles\": {\"fr-CA\": \"Contact renforcé\"}, \"ordre\": 7}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = lire(valeurs(catalogue));

        // Assert
        reponse.andExpect(jsonPath("$.elements[0].libelles.fr-CA").value("Contact renforcé"))
                .andExpect(jsonPath("$.elements[0].ordre").value(7))
                .andExpect(jsonPath("$.elements[0].code").value("CONTACT"));
    }

    @Test
    void doitRangerEnTeteUneValeurModifieeSansOrdre() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        envoyer(put(valeurs(catalogue) + "/" + valeur), "{\"libelles\": {\"fr-CA\": \"Contact\"}}");

        // Act
        ResultActions reponse = lire(valeurs(catalogue));

        // Assert
        reponse.andExpect(jsonPath("$.elements[0].ordre").value(0));
    }

    @Test
    void doitIsolerLesValeursDUnCatalogueDUnAutreTenant() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = mvc.perform(get(valeurs(catalogue))
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitIsolerLAjoutDeValeurDansUnCatalogueDUnAutreTenant() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = mvc.perform(post(valeurs(catalogue))
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "referentiel.administrer"))
                .contentType(MediaType.APPLICATION_JSON).content(CONTACT));

        // Assert
        reponse.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("referentiel.catalogue.introuvable"));
    }

    @Test
    void doitNeListerAucunCatalogueDUnAutreTenant() throws Exception {
        // Arrange
        idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = mvc.perform(get(CATALOGUES)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doitRefuserLaCreationDeCatalogueSansPermissionDAdministrer() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(post(CATALOGUES)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "referentiel.lire"))
                .contentType(MediaType.APPLICATION_JSON).content(PRECAUTIONS));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLAjoutDeValeurSansPermissionDAdministrer() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = mvc.perform(post(valeurs(catalogue))
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "referentiel.lire"))
                .contentType(MediaType.APPLICATION_JSON).content(CONTACT));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaLectureDesCataloguesSansPermission() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(CATALOGUES)
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "organisation.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    static String valeurs(String catalogue) {
        return CATALOGUES + "/" + catalogue + "/valeurs";
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions lire(String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, administrateur));
    }

    static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(),
                "$.id");
    }
}
