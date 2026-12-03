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
    private static final String PATHOGENES = "{\"code\": \"pathogene\", \"libelles\": {\"fr-CA\": \"Pathogènes\"}}";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "referentiel.lire", "referentiel.administrer");
    @Test
    void doitResoudreLeCodeSourceVersLaValeurCible() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));

        // Act
        ResultActions reponse = lire(RESOLUTIONS + "?systemeSource=SIL-P&catalogue=pathogene&codeSource=MRSA");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.estResolu").value(true))
                .andExpect(jsonPath("$.valeur.id").value(pathogenes.sarm()))
                .andExpect(jsonPath("$.valeur.code").value("SARM"));
    }

    @Test
    void doitRepondreSansCorrespondancePourUnCodeInconnu() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));

        // Act
        ResultActions reponse = lire(RESOLUTIONS + "?systemeSource=SIL-P&catalogue=pathogene&codeSource=VRE");

        // Assert
        reponse.andExpect(status().isOk())
                .andExpect(jsonPath("$.estResolu").value(false))
                .andExpect(jsonPath("$.valeur").value(nullValue()));
    }

    @Test
    void doitResoudreSelonLaCorrespondanceEnVigueurALaDateDemandee() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        String ancienne = idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));
        String staph = idCree(envoyer(post(valeurs(pathogenes.catalogue())),
                "{\"code\": \"STAPH\", \"libelles\": {\"fr-CA\": \"Staphylocoque\"}, \"effetDu\": \"2020-01-01\"}"));
        idCree(remplacer(pathogenes.catalogue(), ancienne, staph, "2026-01-01"));

        // Act
        ResultActions reponse = lire(RESOLUTIONS + "?systemeSource=SIL-P&catalogue=pathogene&codeSource=MRSA"
                + "&date=2025-12-31");

        // Assert
        reponse.andExpect(jsonPath("$.valeur.code").value("SARM"));
    }

    @Test
    void doitResoudreVersLaNouvelleCibleApresRemplacement() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        String ancienne = idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));
        String staph = idCree(envoyer(post(valeurs(pathogenes.catalogue())),
                "{\"code\": \"STAPH\", \"libelles\": {\"fr-CA\": \"Staphylocoque\"}, \"effetDu\": \"2020-01-01\"}"));
        idCree(remplacer(pathogenes.catalogue(), ancienne, staph, "2026-01-01"));

        // Act
        ResultActions reponse = lire(RESOLUTIONS + "?systemeSource=SIL-P&catalogue=pathogene&codeSource=MRSA"
                + "&date=2026-01-01");

        // Assert
        reponse.andExpect(jsonPath("$.valeur.code").value("STAPH"));
    }

    @Test
    void doitGarderLAncienneCorrespondanceDansLHistorique() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        String ancienne = idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));
        String nouvelle = idCree(remplacer(pathogenes.catalogue(), ancienne, pathogenes.sarm(), "2026-01-01"));

        // Act
        ResultActions reponse = lire(correspondances(pathogenes.catalogue()));

        // Assert
        reponse.andExpect(jsonPath("$.total").value(2))
                .andExpect(jsonPath("$.elements[0].id").value(nouvelle))
                .andExpect(jsonPath("$.elements[0].estEnVigueur").value(true))
                .andExpect(jsonPath("$.elements[1].id").value(ancienne))
                .andExpect(jsonPath("$.elements[1].systemeSource").value("SIL-P"))
                .andExpect(jsonPath("$.elements[1].codeSource").value("MRSA"))
                .andExpect(jsonPath("$.elements[1].valeurId").value(pathogenes.sarm()))
                .andExpect(jsonPath("$.elements[1].codeValeur").value("SARM"))
                .andExpect(jsonPath("$.elements[1].catalogueId").value(pathogenes.catalogue()))
                .andExpect(jsonPath("$.elements[1].effetDu").value("2020-01-01"))
                .andExpect(jsonPath("$.elements[1].effetAu").value("2026-01-01"))
                .andExpect(jsonPath("$.elements[1].estEnVigueur").value(false));
    }

    @Test
    void doitNeListerQueLesCorrespondancesEnVigueurALaDateDemandee() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        String ancienne = idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));
        String nouvelle = idCree(remplacer(pathogenes.catalogue(), ancienne, pathogenes.sarm(), "2026-01-01"));

        // Act
        ResultActions reponse = lire(correspondances(pathogenes.catalogue()) + "?enVigueurLe=2026-06-01&taille=5");

        // Assert
        reponse.andExpect(jsonPath("$.total").value(1)).andExpect(jsonPath("$.elements[0].id").value(nouvelle));
    }

    @Test
    void doitIndiquerLEmplacementDeLaCorrespondanceCreee() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();

        // Act
        ResultActions reponse = correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm());

        // Assert
        reponse.andExpect(status().isCreated()).andExpect(header().string(HttpHeaders.LOCATION,
                correspondances(pathogenes.catalogue()) + "/"
                        + JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id")));
    }

    @Test
    void doitRefuserUneSecondeCorrespondanceEnVigueur() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));

        // Act
        ResultActions reponse = correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm());

        // Assert
        reponse.andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("referentiel.correspondance.collision"));
    }

    @Test
    void doitRefuserDeRemplacerDeuxFoisLaMemeCorrespondance() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        String ancienne = idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));
        idCree(remplacer(pathogenes.catalogue(), ancienne, pathogenes.sarm(), "2026-01-01"));

        // Act
        ResultActions reponse = remplacer(pathogenes.catalogue(), ancienne, pathogenes.sarm(), "2026-02-01");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("referentiel.correspondance.remplacee"));
    }

    @Test
    void doitRefuserPourCibleUneValeurDUnAutreCatalogue() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        String precautions = idCree(envoyer(post(CATALOGUES), CatalogueControllerTest.PRECAUTIONS));
        String contact = idCree(envoyer(post(valeurs(precautions)), CatalogueControllerTest.CONTACT));

        // Act
        ResultActions reponse = correspondre(pathogenes.catalogue(), "MRSA", contact);

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("valeurId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("referentiel.correspondance.cible-invalide"));
    }

    @Test
    void doitRefuserPourCibleUneValeurRetiree() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        envoyer(post(valeurs(pathogenes.catalogue()) + "/" + pathogenes.sarm() + "/retrait"), "{\"date\": \"2020-01-01\"}");

        // Act
        ResultActions reponse = correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm());

        // Assert
        reponse.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("valeurId"));
    }

    @Test
    void doitExigerLaValeurCible() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();

        // Act
        ResultActions reponse = envoyer(post(correspondances(pathogenes.catalogue())),
                "{\"systemeSource\": \"SIL-P\", \"codeSource\": \"MRSA\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("valeurId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("referentiel.correspondance.valeur-requise"));
    }

    @Test
    void doitExigerLaCibleEtLaDateDuRemplacement() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        String ancienne = idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));

        // Act
        ResultActions reponse = envoyer(post(correspondances(pathogenes.catalogue()) + "/" + ancienne + "/remplacement"),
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
        ResultActions reponse = lire(RESOLUTIONS + "?catalogue=Pathogene");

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
        Pathogenes pathogenes = pathogenes();
        idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));

        // Act
        ResultActions reponse = mvc.perform(get(RESOLUTIONS + "?systemeSource=SIL-P&catalogue=pathogene&codeSource=MRSA")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isOk()).andExpect(jsonPath("$.estResolu").value(false));
    }

    @Test
    void doitIsolerLesCorrespondancesDUnCatalogueDUnAutreTenant() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();

        // Act
        ResultActions reponse = mvc.perform(get(correspondances(pathogenes.catalogue()))
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isNotFound());
    }

    @Test
    void doitIsolerLeRemplacementDUneCorrespondanceDUnAutreTenant() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();
        String ancienne = idCree(correspondre(pathogenes.catalogue(), "MRSA", pathogenes.sarm()));

        // Act
        ResultActions reponse = mvc.perform(post(correspondances(pathogenes.catalogue()) + "/" + ancienne
                + "/remplacement").header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(),
                "referentiel.administrer")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"valeurId\": \"" + pathogenes.sarm() + "\", \"date\": \"2026-01-01\"}"));

        // Assert
        reponse.andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("referentiel.correspondance.introuvable"));
    }

    @Test
    void doitRefuserLaCreationDeCorrespondanceSansPermissionDAdministrer() throws Exception {
        // Arrange
        Pathogenes pathogenes = pathogenes();

        // Act
        ResultActions reponse = mvc.perform(post(correspondances(pathogenes.catalogue()))
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "referentiel.lire"))
                .contentType(MediaType.APPLICATION_JSON).content("{}"));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaResolutionSansPermissionDeLecture() throws Exception {
        // Act
        ResultActions reponse = mvc.perform(get(RESOLUTIONS + "?systemeSource=SIL-P&catalogue=pathogene&codeSource=X")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "organisation.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private record Pathogenes(String catalogue, String sarm) {
    }

    private Pathogenes pathogenes() throws Exception {
        String id = idCree(envoyer(post(CATALOGUES), PATHOGENES));
        return new Pathogenes(id, idCree(envoyer(post(valeurs(id)),
                "{\"code\": \"SARM\", \"libelles\": {\"fr-CA\": \"SARM\"}, \"effetDu\": \"2020-01-01\"}")));
    }

    private static String correspondances(String catalogue) {
        return CATALOGUES + "/" + catalogue + "/correspondances";
    }

    private ResultActions correspondre(String catalogue, String codeSource, String valeur) throws Exception {
        return envoyer(post(correspondances(catalogue)), "{\"systemeSource\": \"SIL-P\", \"codeSource\": \"" + codeSource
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
