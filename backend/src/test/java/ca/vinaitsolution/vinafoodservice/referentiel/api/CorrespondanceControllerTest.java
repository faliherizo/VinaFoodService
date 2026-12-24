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

import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.CATALOGUES;
import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.idCree;
import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.valeurs;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** MT-04 de bout en bout sur PostgreSQL réel : correspondances et résolution (CA-4 à CA-6, CA-8, CA-9). */
class CorrespondanceControllerTest extends IntegrationPostgres {

    private static final String RESOLUTIONS = "/api/v1/referentiels/resolutions";
    private static final String ALLERGENES = "{\"code\": \"allergene\", \"libelles\": {\"fr-CA\": \"Allergènes\"}}";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "referentiel.lire", "referentiel.administrer");
    @Test
    void doitResoudreLeCodeSourceVersLaValeurCible() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));

        // Act
        ResultActions reponse = lire(RESOLUTIONS + "?systemeSource=FOURN-A&catalogue=allergene&codeSource=SES-1");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.estResolu").value(true))
                .andExpect(jsonPath("$.valeur.id").value(allergenes.sesame()))
                .andExpect(jsonPath("$.valeur.code").value("SESAME"));
    }

    @Test
    void doitRepondreSansCorrespondancePourUnCodeInconnu() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));

        // Act
        ResultActions reponse = lire(RESOLUTIONS + "?systemeSource=FOURN-A&catalogue=allergene&codeSource=WHT-1");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.estResolu").value(false))
                .andExpect(jsonPath("$.valeur").value(nullValue()));
    }

    @Test
    void doitResoudreSelonLaCorrespondanceEnVigueurALaDateDemandee() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        String ancienne = idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));
        String soja = idCree(envoyer(post(valeurs(allergenes.catalogue())),
                "{\"code\": \"SOJA\", \"libelles\": {\"fr-CA\": \"Soja\"}, \"effetDu\": \"2020-01-01\"}"));
        idCree(remplacer(allergenes.catalogue(), ancienne, soja, "2026-01-01"));

        // Act
        ResultActions reponse = lire(RESOLUTIONS + "?systemeSource=FOURN-A&catalogue=allergene&codeSource=SES-1"
                + "&date=2025-12-31");

        // Assert
        reponse.andExpect(jsonPath("$.valeur.code").value("SESAME"));
    }

    @Test
    void doitResoudreVersLaNouvelleCibleApresRemplacement() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        String ancienne = idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));
        String soja = idCree(envoyer(post(valeurs(allergenes.catalogue())),
                "{\"code\": \"SOJA\", \"libelles\": {\"fr-CA\": \"Soja\"}, \"effetDu\": \"2020-01-01\"}"));
        idCree(remplacer(allergenes.catalogue(), ancienne, soja, "2026-01-01"));

        // Act
        ResultActions reponse = lire(RESOLUTIONS + "?systemeSource=FOURN-A&catalogue=allergene&codeSource=SES-1"
                + "&date=2026-01-01");

        // Assert
        reponse.andExpect(jsonPath("$.valeur.code").value("SOJA"));
    }

    @Test
    void doitGarderLAncienneCorrespondanceDansLHistorique() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        String ancienne = idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));
        String nouvelle = idCree(remplacer(allergenes.catalogue(), ancienne, allergenes.sesame(), "2026-01-01"));

        // Act
        ResultActions reponse = lire(correspondances(allergenes.catalogue()));

        // Assert
        reponse.andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].id").value(nouvelle))
                .andExpect(jsonPath("$.elements[0].estEnVigueur").value(true))
                .andExpect(jsonPath("$.elements[1].id").value(ancienne))
                .andExpect(jsonPath("$.elements[1].systemeSource").value("FOURN-A"))
                .andExpect(jsonPath("$.elements[1].codeSource").value("SES-1"))
                .andExpect(jsonPath("$.elements[1].valeurId").value(allergenes.sesame()))
                .andExpect(jsonPath("$.elements[1].codeValeur").value("SESAME"))
                .andExpect(jsonPath("$.elements[1].catalogueId").value(allergenes.catalogue()))
                .andExpect(jsonPath("$.elements[1].effetDu").value("2020-01-01"))
                .andExpect(jsonPath("$.elements[1].effetAu").value("2026-01-01"))
                .andExpect(jsonPath("$.elements[1].estEnVigueur").value(false));
    }

    @Test
    void doitNeListerQueLesCorrespondancesEnVigueurALaDateDemandee() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        String ancienne = idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));
        String nouvelle = idCree(remplacer(allergenes.catalogue(), ancienne, allergenes.sesame(), "2026-01-01"));

        // Act
        ResultActions reponse = lire(correspondances(allergenes.catalogue()) + "?enVigueurLe=2026-06-01&taille=5");

        // Assert
        reponse.andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].id").value(nouvelle));
    }

    @Test
    void doitIndiquerLEmplacementDeLaCorrespondanceCreee() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();

        // Act
        ResultActions reponse = correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame());

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION,
                correspondances(allergenes.catalogue()) + "/"
                        + JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id")));
    }

    @Test
    void doitRefuserUneSecondeCorrespondanceEnVigueur() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));

        // Act
        ResultActions reponse = correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame());

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("referentiel.correspondance.collision"));
    }

    @Test
    void doitRefuserDeRemplacerDeuxFoisLaMemeCorrespondance() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        String ancienne = idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));
        idCree(remplacer(allergenes.catalogue(), ancienne, allergenes.sesame(), "2026-01-01"));

        // Act
        ResultActions reponse = remplacer(allergenes.catalogue(), ancienne, allergenes.sesame(), "2026-02-01");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("referentiel.correspondance.remplacee"));
    }

    @Test
    void doitRefuserPourCibleUneValeurDUnAutreCatalogue() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        String preparations = idCree(envoyer(post(CATALOGUES), CatalogueControllerTest.PREPARATIONS));
        String cru = idCree(envoyer(post(valeurs(preparations)), CatalogueControllerTest.CRU));

        // Act
        ResultActions reponse = correspondre(allergenes.catalogue(), "SES-1", cru);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("valeurId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("referentiel.correspondance.cible-invalide"));
    }

    @Test
    void doitRefuserPourCibleUneValeurRetiree() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        envoyer(post(valeurs(allergenes.catalogue()) + "/" + allergenes.sesame() + "/retrait"), "{\"date\": \"2020-01-01\"}");

        // Act
        ResultActions reponse = correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame());

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("valeurId"));
    }

    @Test
    void doitExigerLaValeurCible() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();

        // Act
        ResultActions reponse = envoyer(post(correspondances(allergenes.catalogue())),
                "{\"systemeSource\": \"FOURN-A\", \"codeSource\": \"SES-1\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("valeurId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("referentiel.correspondance.valeur-requise"));
    }

    @Test
    void doitExigerLaCibleEtLaDateDuRemplacement() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        String ancienne = idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));

        // Act
        ResultActions reponse = envoyer(post(correspondances(allergenes.catalogue()) + "/" + ancienne + "/remplacement"),
                "{}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs", hasSize(2)))
                .andExpect(jsonPath("$.erreurs[0].champ").value("valeurId"))
                .andExpect(jsonPath("$.erreurs[1].champ").value("date"))
                .andExpect(jsonPath("$.erreurs[1].code").value("referentiel.correspondance.date-requise"));
    }

    @Test
    void doitRapporterLesParametresDeResolutionInvalides() throws Exception {
        // Act
        ResultActions reponse = lire(RESOLUTIONS + "?catalogue=Allergene");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs", hasSize(3)))
                .andExpect(jsonPath("$.erreurs[0].champ").value("systemeSource"))
                .andExpect(jsonPath("$.erreurs[1].champ").value("catalogue"))
                .andExpect(jsonPath("$.erreurs[2].champ").value("codeSource"));
    }

    @Test
    void doitNeRienResoudreDepuisUnAutreTenant() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));

        // Act
        ResultActions reponse = mvc.perform(get(RESOLUTIONS + "?systemeSource=FOURN-A&catalogue=allergene&codeSource=SES-1")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.estResolu").value(false));
    }

    @Test
    void doitIsolerLesCorrespondancesDUnCatalogueDUnAutreTenant() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();

        // Act
        ResultActions reponse = mvc.perform(get(correspondances(allergenes.catalogue()))
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitIsolerLeRemplacementDUneCorrespondanceDUnAutreTenant() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();
        String ancienne = idCree(correspondre(allergenes.catalogue(), "SES-1", allergenes.sesame()));

        // Act
        ResultActions reponse = mvc.perform(post(correspondances(allergenes.catalogue()) + "/" + ancienne
                + "/remplacement").header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(),
                "referentiel.administrer")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"valeurId\": \"" + allergenes.sesame() + "\", \"date\": \"2026-01-01\"}"));

        // Assert
        reponse.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("referentiel.correspondance.introuvable"));
    }

    @Test
    void doitRefuserLaCreationDeCorrespondanceSansPermissionDAdministrer() throws Exception {
        // Arrange
        Allergenes allergenes = allergenes();

        // Act
        ResultActions reponse = mvc.perform(post(correspondances(allergenes.catalogue()))
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "referentiel.lire"))
                .contentType(MediaType.APPLICATION_JSON).content("{}"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaResolutionSansPermissionDeLecture() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(RESOLUTIONS + "?systemeSource=FOURN-A&catalogue=allergene&codeSource=X")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "organisation.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private record Allergenes(String catalogue, String sesame) {
    }

    private Allergenes allergenes() throws Exception {
        String id = idCree(envoyer(post(CATALOGUES), ALLERGENES));
        return new Allergenes(id, idCree(envoyer(post(valeurs(id)),
                "{\"code\": \"SESAME\", \"libelles\": {\"fr-CA\": \"SESAME\"}, \"effetDu\": \"2020-01-01\"}")));
    }

    private static String correspondances(String catalogue) {
        return CATALOGUES + "/" + catalogue + "/correspondances";
    }

    private ResultActions correspondre(String catalogue, String codeSource, String valeur) throws Exception {
        return envoyer(post(correspondances(catalogue)), "{\"systemeSource\": \"FOURN-A\", \"codeSource\": \"" + codeSource
                + "\", \"valeurId\": \"" + valeur + "\", \"effetDu\": \"2020-01-01\"}");
    }

    private ResultActions remplacer(String catalogue, String correspondance, String valeur, String date)
            throws Exception {
        return envoyer(post(correspondances(catalogue) + "/" + correspondance + "/remplacement"),
                "{\"valeurId\": \"" + valeur + "\", \"date\": \"" + date + "\"}");
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions lire(String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, administrateur));
    }
}
