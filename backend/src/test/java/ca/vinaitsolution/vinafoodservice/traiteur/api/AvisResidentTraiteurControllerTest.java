package ca.vinaitsolution.vinafoodservice.traiteur.api;

import ca.vinaitsolution.vinafoodservice.cout.doublure.CoutJeuEssai;
import ca.vinaitsolution.vinafoodservice.support.IntegrationPostgres;
import ca.vinaitsolution.vinafoodservice.support.Jetons;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Avis au résident par courriel consenti, de bout en bout sur PostgreSQL réel (VF-43, ADR 0171) : paramètre du tenant, adresse et
 * consentement, notification préparée dans la transaction du geste du chef, effacement à l'état final, lecture réservée au demandeur.
 */
class AvisResidentTraiteurControllerTest extends IntegrationPostgres {

    private static final String TRAITEUR = "/api/v1/traiteur";
    private static final String CATALOGUES = "/api/v1/referentiels/catalogues";
    private static final String ADRESSE = "resident@exemple.ca";

    private final LocalDate service = LocalDate.now(ZoneOffset.UTC).plusDays(10);
    private CoutJeuEssai jeu;
    private String administrateur;
    private String resident;
    private String chef;
    private String type;

    @BeforeEach
    void preparer() throws Exception {
        jeu = new CoutJeuEssai(proprietaire()).preparer();
        administrateur = Jetons.porteur(jeu.locataire, "traiteur.parametrer", "traiteur.lire", "referentiel.lire",
                "referentiel.administrer");
        resident = Jetons.porteur(jeu.locataire, "traiteur.demander");
        chef = Jetons.porteur(jeu.locataire, "traiteur.lire", "traiteur.examiner");
        type = valeurDesignee();
    }

    @Test
    void doitActiverLeCanalSurLaVersionLueEtLAnnoncerAuResident() throws Exception {
        // Arrange
        envoyer(get(TRAITEUR + "/references"), resident).andExpect(jsonPath("$.avisCourrielResident").value(false));

        // Act
        ResultActions reponse = envoyer(put(TRAITEUR + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), administrateur,
                "{\"delaiMinimalHeures\": 72, \"avisCourrielResident\": true}");

        // Assert
        reponse.andExpect(status().isNoContent());
        envoyer(get(TRAITEUR + "/parametres"), administrateur).andExpect(jsonPath("$.avisCourrielResident").value(true))
                .andExpect(jsonPath("$.version").value(1));
        envoyer(get(TRAITEUR + "/references"), resident).andExpect(jsonPath("$.avisCourrielResident").value(true));
    }

    @Test
    void doitRefuserUneAdresseSansCanalActifPuisSansConsentement() throws Exception {
        // Act
        ResultActions canalInactif = envoyer(post(TRAITEUR + "/demandes"), resident, depot(", \"courrielAvis\": \"" + ADRESSE
                + "\", \"consentementAvis\": true"));

        // Assert
        canalInactif.andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("courrielAvis"))
                .andExpect(jsonPath("$.erreurs[0].code").value("traiteur.avis.canal-inactif"));
        activerLeCanal();
        envoyer(post(TRAITEUR + "/demandes"), resident, depot(", \"courrielAvis\": \"" + ADRESSE + "\""))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.erreurs[0].champ").value("consentementAvis"))
                .andExpect(jsonPath("$.erreurs[0].code").value("traiteur.avis.consentement-requis"));
    }

    @Test
    void doitAviserLeResidentDuRefusSansRienDireDuMotifEtEffacerSonAdresse() throws Exception {
        // Arrange
        activerLeCanal();
        String id = deposerAvecAdresse();
        envoyer(get(TRAITEUR + "/mes-demandes"), resident).andExpect(jsonPath("$.elements[0].courrielAvis").value(ADRESSE));
        envoyer(get(TRAITEUR + "/demandes/" + id), chef).andExpect(jsonPath("$.avisCourriel").value(true))
                .andExpect(content().string(not(containsString(ADRESSE))));
        envoyer(get(TRAITEUR + "/demandes").param("siteId", jeu.site.toString()).param("etats", "SOUMISE"), chef)
                .andExpect(jsonPath("$.elements[0].avisCourriel").value(true)).andExpect(content().string(not(containsString(ADRESSE))));

        // Act
        ResultActions refus = envoyer(post(TRAITEUR + "/demandes/" + id + "/decisions"), chef,
                "{\"decision\": \"REFUSER\", \"message\": \"Cuisine fermée\"}");

        // Assert
        refus.andExpect(status().isNoContent());
        assertThat(notifications()).containsExactly(Map.of("type", "DEMANDE_TRAITEUR", "destinataire", ADRESSE));
        assertThat(adresseEnregistree(id)).isNull();
        envoyer(get(TRAITEUR + "/mes-demandes"), resident).andExpect(jsonPath("$.elements[0].courrielAvis").value(nullValue()));
        envoyer(get(TRAITEUR + "/demandes/" + id), chef).andExpect(jsonPath("$.avisCourriel").value(false));
    }

    @Test
    void doitRetirerLAdresseTantQueLaDemandeNEstPasFinale() throws Exception {
        // Arrange
        activerLeCanal();
        String id = deposerAvecAdresse();
        String voisin = Jetons.porteur(jeu.locataire, "traiteur.demander", "traiteur.lire");

        // Act
        ResultActions retrait = envoyer(delete(TRAITEUR + "/demandes/" + id + "/avis-courriel"), resident);

        // Assert
        retrait.andExpect(status().isNoContent());
        assertThat(adresseEnregistree(id)).isNull();
        envoyer(delete(TRAITEUR + "/demandes/" + id + "/avis-courriel"), voisin).andExpect(status().isNotFound());
        envoyer(delete(TRAITEUR + "/demandes/" + id + "/avis-courriel"), chef).andExpect(status().isForbidden());
        envoyer(post(TRAITEUR + "/demandes/" + id + "/annulation"), resident).andExpect(status().isNoContent());
        envoyer(delete(TRAITEUR + "/demandes/" + id + "/avis-courriel"), resident).andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("traiteur.demande.transition-invalide"));
        assertThat(notifications()).isEmpty();
    }

    @Test
    void doitRetirerLAdresseQuandLaModificationNEnDonnePlus() throws Exception {
        // Arrange
        activerLeCanal();
        String id = deposerAvecAdresse();

        // Act
        ResultActions modification = envoyer(put(TRAITEUR + "/demandes/" + id), resident, besoin(14, ""));

        // Assert
        modification.andExpect(status().isNoContent());
        assertThat(adresseEnregistree(id)).isNull();
    }

    @Test
    void doitRefuserEnBaseUneAdresseSurUneDemandeFinale() throws Exception {
        // Arrange
        activerLeCanal();
        String id = deposerAvecAdresse();
        envoyer(post(TRAITEUR + "/demandes/" + id + "/annulation"), resident).andExpect(status().isNoContent());

        // Act & Assert
        assertThatThrownBy(() -> proprietaire().sql("UPDATE traiteur.demande SET courriel_avis = :a WHERE id = :id")
                .param("a", ADRESSE).param("id", UUID.fromString(id)).update()).hasMessageContaining("demande_avis_final_ck");
    }

    private void activerLeCanal() throws Exception {
        envoyer(put(TRAITEUR + "/parametres").header(HttpHeaders.IF_MATCH, "\"0\""), administrateur,
                "{\"delaiMinimalHeures\": 72, \"avisCourrielResident\": true}").andExpect(status().isNoContent());
    }

    private String deposerAvecAdresse() throws Exception {
        ResultActions reponse = envoyer(post(TRAITEUR + "/demandes"), resident, depot(", \"courrielAvis\": \"" + ADRESSE
                + "\", \"consentementAvis\": true")).andExpect(status().isCreated());
        return JsonPath.read(reponse.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String depot(String avis) {
        return "{\"siteId\": \"" + jeu.site + "\", " + besoin(12, avis).substring(1);
    }

    private String besoin(int personnes, String avis) {
        return "{\"typeTraiteurId\": \"" + type + "\", \"date\": \"" + service + "\", \"heure\": \"12:00\", \"personnes\": " + personnes
                + ", \"lieu\": \"Salle commune\"" + avis + "}";
    }

    private String adresseEnregistree(String id) {
        return proprietaire().sql("SELECT courriel_avis FROM traiteur.demande WHERE id = :id").param("id", UUID.fromString(id))
                .query(String.class).optional().orElse(null);
    }

    private List<Map<String, Object>> notifications() {
        return proprietaire().sql("SELECT type, destinataire FROM notification.notification WHERE locataire_id = :t")
                .param("t", jeu.locataire).query().listOfRows();
    }

    private String valeurDesignee() throws Exception {
        String catalogue = idCree(envoyer(post(CATALOGUES), administrateur, "{\"code\": \"traiteur-types\", \"libelles\": {\"fr-CA\": "
                + "\"Catalogue\"}}"));
        String valeur = idCree(envoyer(post(CATALOGUES + "/" + catalogue + "/valeurs"), administrateur, "{\"code\": \"BUFFET\", "
                + "\"libelles\": {\"fr-CA\": \"BUFFET\"}, \"effetDu\": \"2026-01-01\"}"));
        envoyer(post("/api/v1/referentiels/designations"), administrateur, "{\"role\": \"traiteur.types\", \"catalogueId\": \""
                + catalogue + "\"}").andExpect(status().isNoContent());
        return valeur;
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton));
    }

    private ResultActions envoyer(MockHttpServletRequestBuilder requete, String jeton, String corps) throws Exception {
        return mvc.perform(requete.header(HttpHeaders.AUTHORIZATION, jeton).contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static String idCree(ResultActions reponse) throws Exception {
        return JsonPath.read(reponse.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }
}
