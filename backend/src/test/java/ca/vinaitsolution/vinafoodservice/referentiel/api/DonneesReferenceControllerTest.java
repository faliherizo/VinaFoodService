package ca.vinaitsolution.vinafoodservice.referentiel.api;

import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.util.UUID;

import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.CATALOGUES;
import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.CONTACT;
import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.PRECAUTIONS;
import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.idCree;
import static ca.vinaitsolution.vinafoodservice.referentiel.api.CatalogueControllerTest.valeurs;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** MT-04 bis de bout en bout sur PostgreSQL réel : libellés d'un catalogue, suspension et réactivation (CA-1 à CA-9). */
class DonneesReferenceControllerTest extends IntegrationPostgres {

    private static final String LIBELLES_MODIFIES = "{\"libelles\": {\"fr-CA\": \"Précautions additionnelles\", "
            + "\"en-CA\": \"Additional precautions\"}}";

    private final UUID locataire = UUID.randomUUID();
    private final String administrateur = Jetons.porteur(locataire, "referentiel.lire", "referentiel.administrer");

    @Test
    void doitModifierLesLibellesDuCatalogueSansChangerSonCode() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = envoyer(put(CATALOGUES + "/" + catalogue).header(HttpHeaders.IF_MATCH, "\"0\""), LIBELLES_MODIFIES);

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(CATALOGUES).andExpect(jsonPath("$[0].code").value("type-precaution"))
                .andExpect(jsonPath("$[0].libelles.fr-CA").value("Précautions additionnelles"))
                .andExpect(jsonPath("$[0].libelles.en-CA").value("Additional precautions"));
    }

    @Test
    void doitRefuserDesLibellesDeCatalogueSansFrancais() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = envoyer(put(CATALOGUES + "/" + catalogue).header(HttpHeaders.IF_MATCH, "\"0\""), "{\"libelles\": {\"en-CA\": \"Precautions\"}}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("libelles"))
                .andExpect(jsonPath("$.erreurs[0].code").value("referentiel.libelles.francais-requis"));
    }

    @Test
    void doitIsolerLaModificationDUnCatalogueDUnAutreTenant() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = mvc.perform(put(CATALOGUES + "/" + catalogue).header(HttpHeaders.IF_MATCH, "\"0\"")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "referentiel.administrer"))
                .contentType(MediaType.APPLICATION_JSON).content(LIBELLES_MODIFIES));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("referentiel.catalogue.introuvable"));
    }

    @Test
    void doitSuspendreUneValeurQuiNEstPlusProposee() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));

        // Act
        ResultActions reponse = action(catalogue, valeur, "suspension");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(valeurs(catalogue)).andExpect(jsonPath("$.elements[0].estSuspendue").value(true))
                .andExpect(jsonPath("$.elements[0].estEnVigueur").value(false));
    }

    @Test
    void doitRefuserUneValeurSuspenduePourCibleDeCorrespondance() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        action(catalogue, valeur, "suspension").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = envoyer(post(CATALOGUES + "/" + catalogue + "/correspondances"),
                "{\"systemeSource\": \"SIL-P\", \"codeSource\": \"CONT\", \"valeurId\": \"" + valeur + "\"}");

        // Assert
        reponse.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs[0].champ").value("valeurId"))
                .andExpect(jsonPath("$.erreurs[0].code").value("referentiel.correspondance.cible-invalide"));
    }

    @Test
    void doitRefuserDeSuspendreDeuxFois() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        action(catalogue, valeur, "suspension").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = action(catalogue, valeur, "suspension");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("referentiel.valeur.deja-suspendue"));
    }

    @Test
    void doitRefuserDeSuspendreUneValeurRetiree() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        envoyer(post(valeurs(catalogue) + "/" + valeur + "/retrait"), "{\"date\": \"2026-01-01\"}")
                .andExpect(status().isNoContent());

        // Act
        ResultActions reponse = action(catalogue, valeur, "suspension");

        // Assert
        reponse.andExpect(status().isUnprocessableContent()).andExpect(jsonPath("$.code").value("referentiel.valeur.retiree"));
    }

    @Test
    void doitReactiverUneValeurSuspendue() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));
        action(catalogue, valeur, "suspension").andExpect(status().isNoContent());

        // Act
        ResultActions reponse = action(catalogue, valeur, "reactivation");

        // Assert
        reponse.andExpect(status().isNoContent());
        lire(valeurs(catalogue)).andExpect(jsonPath("$.elements[0].estSuspendue").value(false))
                .andExpect(jsonPath("$.elements[0].estEnVigueur").value(true));
    }

    @Test
    void doitRefuserDeReactiverUneValeurProposee() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));

        // Act
        ResultActions reponse = action(catalogue, valeur, "reactivation");

        // Assert
        reponse.andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("referentiel.valeur.non-suspendue"));
    }

    @Test
    void doitIsolerLaSuspensionDUneValeurDUnAutreTenant() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));

        // Act
        ResultActions reponse = mvc.perform(post(valeurs(catalogue) + "/" + valeur + "/suspension")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(UUID.randomUUID(), "referentiel.administrer")));

        // Assert
        reponse.andExpect(status().isNotFound()).andExpect(jsonPath("$.code").value("referentiel.valeur.introuvable"));
    }

    @Test
    void doitRefuserLaModificationDuCatalogueSansPermissionDAdministrer() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));

        // Act
        ResultActions reponse = mvc.perform(put(CATALOGUES + "/" + catalogue).header(HttpHeaders.IF_MATCH, "\"0\"")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "referentiel.lire"))
                .contentType(MediaType.APPLICATION_JSON).content(LIBELLES_MODIFIES));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaSuspensionSansPermissionDAdministrer() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));

        // Act
        ResultActions reponse = mvc.perform(post(valeurs(catalogue) + "/" + valeur + "/suspension")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    @Test
    void doitRefuserLaReactivationSansPermissionDAdministrer() throws Exception {
        // Arrange
        String catalogue = idCree(envoyer(post(CATALOGUES), PRECAUTIONS));
        String valeur = idCree(envoyer(post(valeurs(catalogue)), CONTACT));

        // Act
        ResultActions reponse = mvc.perform(post(valeurs(catalogue) + "/" + valeur + "/reactivation")
                .header(HttpHeaders.AUTHORIZATION, Jetons.porteur(locataire, "referentiel.lire")));

        // Assert
        reponse.andExpect(status().isForbidden());
    }

    private ResultActions action(String catalogue, String valeur, String nature) throws Exception {
        return mvc.perform(post(valeurs(catalogue) + "/" + valeur + "/" + nature)
                .header(HttpHeaders.AUTHORIZATION, administrateur));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, administrateur)
                .contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private ResultActions lire(String chemin) throws Exception {
        return mvc.perform(get(chemin).header(HttpHeaders.AUTHORIZATION, administrateur));
    }
}
